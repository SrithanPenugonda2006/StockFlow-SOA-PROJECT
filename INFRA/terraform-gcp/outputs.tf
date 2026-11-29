output "project_id" {
  description = "Google Cloud Project ID."
  value       = var.project_id
}

output "public_ip" {
  description = "Static External IPv4 address assigned to the StockFlow VM."
  value       = google_compute_address.stockflow_ip.address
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
  description = "Command to connect to the VM via Google Cloud CLI."
  value       = "gcloud compute ssh ${google_compute_instance.stockflow_vm.name} --zone=${var.zone} --project=${var.project_id}"
}
