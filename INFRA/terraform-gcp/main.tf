locals {
  name_prefix = "${var.project_name}-${var.environment}"
  api_domain  = trimspace(var.api_domain) != "" ? trimspace(var.api_domain) : "${google_compute_address.stockflow_ip.address}.sslip.io"
}

resource "google_project_service" "compute" {
  service            = "compute.googleapis.com"
  disable_on_destroy = false
}

resource "google_compute_address" "stockflow_ip" {
  name       = "${local.name_prefix}-ip"
  region     = var.region
  depends_on = [google_project_service.compute]
}

resource "google_compute_firewall" "stockflow_web" {
  name    = "${local.name_prefix}-allow-http-https"
  network = "default"

  allow {
    protocol = "tcp"
    ports    = ["80", "443"]
  }

  source_ranges = ["0.0.0.0/0"]
  target_tags   = ["stockflow-backend"]
  depends_on    = [google_project_service.compute]
}

resource "google_compute_instance" "stockflow_vm" {
  name         = "${local.name_prefix}-backend"
  machine_type = var.machine_type
  zone         = var.zone
  tags         = ["stockflow-backend"]

  boot_disk {
    initialize_params {
      image = "ubuntu-os-cloud/ubuntu-2404-lts-amd64"
      size  = var.disk_size_gb
      type  = "pd-balanced"
    }
  }

  network_interface {
    network = "default"
    access_config {
      nat_ip = google_compute_address.stockflow_ip.address
    }
  }

  metadata_startup_script = templatefile("${path.module}/templates/startup.sh.tftpl", {
    repo_url             = var.repo_url
    repo_branch          = var.repo_branch
    api_domain           = local.api_domain
    frontend_base_url    = var.frontend_base_url
    cors_allowed_origins = var.cors_allowed_origins
    db_password          = var.db_password
    jwt_secret           = var.jwt_secret
    spring_mail_username = var.spring_mail_username
    spring_mail_password = var.spring_mail_password
  })

  labels = {
    project     = var.project_name
    environment = var.environment
    managed_by  = "terraform"
  }

  depends_on = [google_project_service.compute]
}
