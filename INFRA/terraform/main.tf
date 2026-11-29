data "aws_vpc" "default" {
  default = true
}

data "aws_subnets" "default" {
  filter {
    name   = "vpc-id"
    values = [data.aws_vpc.default.id]
  }
}

data "aws_ami" "ubuntu_2404" {
  most_recent = true
  owners      = ["099720109477"] # Canonical

  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }

  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }
}

resource "aws_key_pair" "stockflow" {
  count      = trimspace(var.ssh_public_key) != "" ? 1 : 0
  key_name   = "${var.project_name}-${var.environment}-key"
  public_key = trimspace(var.ssh_public_key)
}

resource "aws_security_group" "stockflow_backend" {
  name        = "${var.project_name}-${var.environment}-sg"
  description = "Allow HTTPS/HTTP for Caddy API Gateway reverse proxy and SSH access"
  vpc_id      = data.aws_vpc.default.id

  ingress {
    description = "HTTPS API Gateway (Caddy)"
    from_port   = 443
    to_port     = 443
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  ingress {
    description = "HTTP (ACME TLS verification & HTTPS redirect)"
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  ingress {
    description = "SSH administration"
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = [var.allowed_ssh_cidr]
  }

  egress {
    description = "Allow outbound package installs, Docker pulls, and SMTP/ACME"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name        = "${var.project_name}-${var.environment}-sg"
    Environment = var.environment
    ManagedBy   = "terraform"
  }
}

resource "aws_instance" "stockflow_host" {
  ami                         = data.aws_ami.ubuntu_2404.id
  instance_type               = var.instance_type
  subnet_id                   = data.aws_subnets.default.ids[0]
  vpc_security_group_ids      = [aws_security_group.stockflow_backend.id]
  key_name                    = length(aws_key_pair.stockflow) > 0 ? aws_key_pair.stockflow[0].key_name : null
  associate_public_ip_address = true

  metadata_options {
    http_endpoint = "enabled"
    http_tokens   = "required" # Enforce IMDSv2
  }

  root_block_device {
    volume_type           = "gp3"
    volume_size           = var.root_volume_size_gb
    encrypted             = true
    delete_on_termination = true
  }

  user_data = templatefile("${path.module}/templates/user_data.sh.tftpl", {
    repo_url             = var.repo_url
    repo_branch          = var.repo_branch
    api_domain           = trimspace(var.api_domain)
    eip_public_ip        = aws_eip.stockflow.public_ip
    frontend_base_url    = var.frontend_base_url
    cors_allowed_origins = var.cors_allowed_origins
    db_password          = var.db_password
    jwt_secret           = var.jwt_secret
    spring_mail_username = var.spring_mail_username
    spring_mail_password = var.spring_mail_password
  })

  tags = {
    Name        = "${var.project_name}-${var.environment}-backend"
    Environment = var.environment
    ManagedBy   = "terraform"
  }
}

resource "aws_eip" "stockflow" {
  domain = "vpc"

  tags = {
    Name        = "${var.project_name}-${var.environment}-eip"
    Environment = var.environment
    ManagedBy   = "terraform"
  }
}

resource "aws_eip_association" "stockflow" {
  instance_id   = aws_instance.stockflow_host.id
  allocation_id = aws_eip.stockflow.id
}
