variable "aws_region" {
  description = "AWS region to deploy StockFlow backend infrastructure."
  type        = string
  default     = "ap-south-1"
}

variable "project_name" {
  description = "Resource naming prefix."
  type        = string
  default     = "stockflow"
}

variable "environment" {
  description = "Deployment environment tag."
  type        = string
  default     = "prod"
}

variable "instance_type" {
  description = "EC2 instance type sized for 6 Spring Boot services, 4 PostgreSQL DBs, and Caddy."
  type        = string
  default     = "t3.medium"
}

variable "root_volume_size_gb" {
  description = "EBS root volume size in GB."
  type        = number
  default     = 30
}

variable "ssh_public_key" {
  description = "Optional SSH public key string for EC2 key pair access."
  type        = string
  default     = ""
}

variable "allowed_ssh_cidr" {
  description = "CIDR block allowed to SSH into the EC2 host (restrict to your IP/32 in production)."
  type        = string
  default     = "0.0.0.0/0"
}

variable "repo_url" {
  description = "Git repository URL containing StockFlow."
  type        = string
  default     = "https://github.com/SrithanPenugonda2006/StockFlow-SOA-PROJECT.git"
}

variable "repo_branch" {
  description = "Git branch to deploy."
  type        = string
  default     = "main"
}

variable "api_domain" {
  description = "Optional custom HTTPS domain (e.g. api.srithanpenugonda.in). Leave blank to use automatic <EIP>.sslip.io."
  type        = string
  default     = ""
}

variable "frontend_base_url" {
  description = "Deployed frontend URL used in password reset emails."
  type        = string
  default     = "https://www.srithanpenugonda.in"
}

variable "cors_allowed_origins" {
  description = "Comma-separated exact origins allowed by API Gateway CORS."
  type        = string
  default     = "https://www.srithanpenugonda.in,https://srithanpenugonda.in,http://localhost:5173,http://127.0.0.1:5173"
}

variable "db_password" {
  description = "PostgreSQL password for backend services."
  type        = string
  sensitive   = true
}

variable "jwt_secret" {
  description = "HMAC-SHA256 JWT signing secret (at least 32 characters / 256 bits)."
  type        = string
  sensitive   = true
}

variable "spring_mail_username" {
  description = "Optional SMTP username for password reset/OTP emails."
  type        = string
  default     = ""
  sensitive   = true
}

variable "spring_mail_password" {
  description = "Optional SMTP password/App Password for password reset/OTP emails."
  type        = string
  default     = ""
  sensitive   = true
}
