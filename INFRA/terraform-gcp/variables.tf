variable "project_id" {
  description = "Google Cloud Project ID (shown in the GCP Console project switcher, e.g. subtle-fusion-123456)."
  type        = string
}

variable "region" {
  description = "GCP region to deploy StockFlow backend resources."
  type        = string
  default     = "asia-south1"
}

variable "zone" {
  description = "GCP compute zone inside the selected region."
  type        = string
  default     = "asia-south1-a"
}

variable "project_name" {
  description = "Resource naming prefix."
  type        = string
  default     = "stockflow"
}

variable "environment" {
  description = "Deployment environment label."
  type        = string
  default     = "prod"
}

variable "machine_type" {
  description = "GCE machine type sized for 6 Spring Boot services, 4 PostgreSQL DBs, and Caddy (4 GB RAM)."
  type        = string
  default     = "e2-medium"
}

variable "disk_size_gb" {
  description = "Boot disk size in GB."
  type        = number
  default     = 30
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
  description = "Optional custom HTTPS domain (e.g. api.srithanpenugonda.in). Leave blank to use automatic <StaticIP>.sslip.io."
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
