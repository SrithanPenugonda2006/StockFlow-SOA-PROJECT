# StockFlow Cloud Deployment (Terraform + Docker + Automatic HTTPS)

This repository includes ready-to-run Terraform + Docker Compose + Caddy (automatic HTTPS) infrastructure for **Google Cloud (GCP)**, **Azure**, and **AWS**:

* **Google Cloud (GCP $300 Free Credits):** [`INFRA/terraform-gcp/`](./terraform-gcp)
* **Azure (Azure for Students / Free Account):** [`INFRA/terraform-azure/`](./terraform-azure)
* **AWS:** [`INFRA/terraform/`](./terraform)

All three stacks deploy all 6 Spring Boot microservices (`eureka-server`, `api-gateway`, `auth-service`, `product-service`, `inventory-service`, `order-service`), 4 isolated PostgreSQL 15 databases, and **Caddy** (`BACKEND/caddy/Caddyfile`) for automatic Let's Encrypt HTTPS so `https://www.srithanpenugonda.in` connects without local tunneling.

---

## Option A — Deploy to Google Cloud (GCP Free Trial / $300 Credits)

### 1. Activate Your GCP Free Trial & Billing
In the Google Cloud Console (`My First Project`), click **Try for free** to activate your $300 trial credits and link billing to your project. Copy your **Project ID** from the project dropdown.

### 2. Install Terraform & Google Cloud CLI and Sign In
```bash
brew install terraform
brew install --cask google-cloud-sdk
gcloud auth login
gcloud auth application-default login
gcloud config set project YOUR_GCP_PROJECT_ID
```

### 3. Configure `terraform.tfvars` (Never Commit It)
```bash
cd INFRA/terraform-gcp
cp terraform.tfvars.example terraform.tfvars
```
Fill in `project_id`, `db_password`, and `jwt_secret` (≥ 32 characters). Leave `api_domain = ""` to automatically receive `https://<StaticIP>.sslip.io`.

### 4. Provision Infrastructure
```bash
terraform init
terraform plan
terraform apply
```
Wait **3–5 minutes** for startup script Docker builds and TLS issuance, then verify:
```bash
curl -i "$(terraform output -raw health_check_url)"
```

### 5. Connect Vercel (`https://www.srithanpenugonda.in`)
Set **`VITE_API_BASE_URL`** in Vercel Environment Variables to `terraform output -raw vercel_vite_api_base_url` and click **Redeploy**.

### Cleanup
```bash
cd INFRA/terraform-gcp
terraform destroy
```

---

## Option B — Deploy to Microsoft Azure (Azure for Students / Free Account)

### 1. Push Code to GitHub (`main`)
Ensure `INFRA/` and `BACKEND/` Docker/Caddy changes are pushed to `origin/main` first, because Azure VM `custom_data` clones `main` on boot.

### 2. Install Terraform & Azure CLI and Sign In
```bash
brew install terraform azure-cli
az login
az account show
```

### 3. Ensure You Have an SSH Key
```bash
ls ~/.ssh/id_ed25519.pub || ssh-keygen -t ed25519 -C "stockflow-azure"
cat ~/.ssh/id_ed25519.pub
```

### 4. Configure `terraform.tfvars` (Never Commit It)
```bash
cd INFRA/terraform-azure
cp terraform.tfvars.example terraform.tfvars
```
Fill in:
* `ssh_public_key`: paste the output of `cat ~/.ssh/id_ed25519.pub`
* `db_password`: strong PostgreSQL password
* `jwt_secret`: random string (at least 32 characters)
* Leave `api_domain = ""` to automatically receive an official Azure HTTPS domain (`https://stockflow-prod-<id>.<location>.cloudapp.azure.com`) with zero DNS configuration.

### 5. Provision Infrastructure
```bash
terraform init
terraform plan
terraform apply
```

Wait **3–5 minutes** for cloud-init to build the Docker images and issue the TLS certificate, then verify:
```bash
curl -i "$(terraform output -raw health_check_url)"
```

### 6. Connect Vercel (`https://www.srithanpenugonda.in`)
1. Copy the output of `terraform output -raw vercel_vite_api_base_url`.
2. In **Vercel → Project Settings → Environment Variables**, set **`VITE_API_BASE_URL`** to that `https://...cloudapp.azure.com` URL.
3. Click **Redeploy** in Vercel **Deployments**.

### Cleanup (Delete All Azure Resources)
```bash
cd INFRA/terraform-azure
terraform destroy
```

---

## Option C — Deploy to AWS

See [`INFRA/terraform/`](./terraform):
```bash
brew install terraform awscli
aws configure
cd INFRA/terraform
cp terraform.tfvars.example terraform.tfvars
terraform init && terraform plan && terraform apply
```
