variable "subscription_id" {
  description = "Optional Azure Subscription ID. Leave blank to use the active `az login` / ARM_SUBSCRIPTION_ID subscription."
  type        = string
  default     = ""
}

variable "location" {
  description = "Azure region to deploy StockFlow backend resources."
  type        = string
  default     = "centralindia"
}

variable "project_name" {
  description = "Resource naming prefix."
  type        = string
  default     = "stockflow"
}

variable "environment" {
  description = "Deployment environment name."
  type        = string
  default     = "prod"
}

variable "vm_size" {
  description = "Azure VM SKU sized for 6 Spring Boot services, 4 PostgreSQL containers, and Caddy (4 GB RAM)."
  type        = string
  default     = "Standard_B2s"
}

variable "os_disk_size_gb" {
  description = "OS managed disk size in GB."
  type        = number
  default     = 32
}

variable "admin_username" {
  description = "Linux VM administrator username."
  type        = string
  default     = "azureuser"
}

variable "ssh_public_key" {
  description = "SSH public key string (e.g. contents of ~/.ssh/id_ed25519.pub) for VM access."
  type        = string
}

variable "allowed_ssh_cidr" {
  description = "CIDR block allowed to SSH into the VM (restrict to your IP/32 in production)."
  type        = string
  default     = "*"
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
  description = "Optional custom HTTPS domain (e.g. api.srithanpenugonda.in). Leave blank to use Azure's automatic <dns_label>.<location>.cloudapp.azure.com HTTPS domain."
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
