output "resource_group_name" {
  description = "Azure Resource Group containing all StockFlow resources."
  value       = azurerm_resource_group.stockflow.name
}

output "public_ip" {
  description = "Static Azure Public IP assigned to the StockFlow VM."
  value       = azurerm_public_ip.stockflow.ip_address
}

output "azure_fqdn" {
  description = "Automatic Azure DNS hostname assigned to the Public IP."
  value       = local.azure_fqdn
}

output "api_gateway_https_url" {
  description = "Public HTTPS API Gateway endpoint fronted by Caddy automatic TLS."
  value       = "https://${local.api_domain}"
}

output "vercel_vite_api_base_url" {
  description = "Value to configure as VITE_API_BASE_URL in Vercel Environment Variables."
  value       = "https://${local.api_domain}"
}

output "health_check_url" {
  description = "API Gateway Actuator health probe endpoint."
  value       = "https://${local.api_domain}/actuator/health"
}

output "ssh_command" {
  description = "SSH connection command for VM administration."
  value       = "ssh ${var.admin_username}@${local.azure_fqdn}"
}
