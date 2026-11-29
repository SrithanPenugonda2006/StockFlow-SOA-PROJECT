locals {
  effective_domain = trimspace(var.api_domain) != "" ? trimspace(var.api_domain) : "${aws_eip.stockflow.public_ip}.sslip.io"
  https_base_url   = "https://${local.effective_domain}"
}

output "public_ip" {
  description = "Static Elastic IP assigned to the StockFlow backend host."
  value       = aws_eip.stockflow.public_ip
}

output "api_gateway_https_url" {
  description = "Public HTTPS API Gateway endpoint fronted by Caddy automatic TLS."
  value       = local.https_base_url
}

output "vercel_vite_api_base_url" {
  description = "Value to configure as VITE_API_BASE_URL in Vercel Environment Variables."
  value       = local.https_base_url
}

output "health_check_url" {
  description = "API Gateway Actuator health probe endpoint."
  value       = "${local.https_base_url}/actuator/health"
}

output "ssh_command" {
  description = "SSH connection command for instance administration."
  value       = "ssh ubuntu@${aws_eip.stockflow.public_ip}"
}
