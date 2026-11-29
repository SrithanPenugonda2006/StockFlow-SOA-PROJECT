resource "random_string" "dns_suffix" {
  length  = 6
  upper   = false
  special = false
}

locals {
  name_prefix = "${var.project_name}-${var.environment}"
  dns_label   = "${lower(var.project_name)}-${lower(var.environment)}-${random_string.dns_suffix.result}"
  azure_fqdn  = "${local.dns_label}.${var.location}.cloudapp.azure.com"
  api_domain  = trimspace(var.api_domain) != "" ? trimspace(var.api_domain) : local.azure_fqdn
  tags = {
    Project     = var.project_name
    Environment = var.environment
    ManagedBy   = "terraform"
  }
}

resource "azurerm_resource_group" "stockflow" {
  name     = "${local.name_prefix}-rg"
  location = var.location
  tags     = local.tags
}

resource "azurerm_virtual_network" "stockflow" {
  name                = "${local.name_prefix}-vnet"
  address_space       = ["10.0.0.0/16"]
  location            = azurerm_resource_group.stockflow.location
  resource_group_name = azurerm_resource_group.stockflow.name
  tags                = local.tags
}

resource "azurerm_subnet" "backend" {
  name                 = "${local.name_prefix}-subnet"
  resource_group_name  = azurerm_resource_group.stockflow.name
  virtual_network_name = azurerm_virtual_network.stockflow.name
  address_prefixes     = ["10.0.1.0/24"]
}

resource "azurerm_public_ip" "stockflow" {
  name                = "${local.name_prefix}-pip"
  location            = azurerm_resource_group.stockflow.location
  resource_group_name = azurerm_resource_group.stockflow.name
  allocation_method   = "Static"
  sku                 = "Standard"
  domain_name_label   = local.dns_label
  tags                = local.tags
}

resource "azurerm_network_security_group" "stockflow" {
  name                = "${local.name_prefix}-nsg"
  location            = azurerm_resource_group.stockflow.location
  resource_group_name = azurerm_resource_group.stockflow.name
  tags                = local.tags

  security_rule {
    name                       = "AllowHTTPS"
    priority                   = 100
    direction                  = "Inbound"
    access                     = "Allow"
    protocol                   = "Tcp"
    source_port_range          = "*"
    destination_port_range     = "443"
    source_address_prefix      = "*"
    destination_address_prefix = "*"
  }

  security_rule {
    name                       = "AllowHTTP"
    priority                   = 110
    direction                  = "Inbound"
    access                     = "Allow"
    protocol                   = "Tcp"
    source_port_range          = "*"
    destination_port_range     = "80"
    source_address_prefix      = "*"
    destination_address_prefix = "*"
  }

  security_rule {
    name                       = "AllowSSH"
    priority                   = 120
    direction                  = "Inbound"
    access                     = "Allow"
    protocol                   = "Tcp"
    source_port_range          = "*"
    destination_port_range     = "22"
    source_address_prefix      = var.allowed_ssh_cidr
    destination_address_prefix = "*"
  }
}

resource "azurerm_network_interface" "stockflow" {
  name                = "${local.name_prefix}-nic"
  location            = azurerm_resource_group.stockflow.location
  resource_group_name = azurerm_resource_group.stockflow.name
  tags                = local.tags

  ip_configuration {
    name                          = "internal"
    subnet_id                     = azurerm_subnet.backend.id
    private_ip_address_allocation = "Dynamic"
    public_ip_address_id          = azurerm_public_ip.stockflow.id
  }
}

resource "azurerm_network_interface_security_group_association" "stockflow" {
  network_interface_id      = azurerm_network_interface.stockflow.id
  network_security_group_id = azurerm_network_security_group.stockflow.id
}

resource "azurerm_linux_virtual_machine" "stockflow" {
  name                = "${local.name_prefix}-vm"
  resource_group_name = azurerm_resource_group.stockflow.name
  location            = azurerm_resource_group.stockflow.location
  size                = var.vm_size
  admin_username      = var.admin_username
  tags                = local.tags

  network_interface_ids = [
    azurerm_network_interface.stockflow.id,
  ]

  admin_ssh_key {
    username   = var.admin_username
    public_key = trimspace(var.ssh_public_key)
  }

  os_disk {
    caching              = "ReadWrite"
    storage_account_type = "StandardSSD_LRS"
    disk_size_gb         = var.os_disk_size_gb
  }

  source_image_reference {
    publisher = "Canonical"
    offer     = "ubuntu-24_04-lts"
    sku       = "server"
    version   = "latest"
  }

  custom_data = base64encode(templatefile("${path.module}/templates/cloud_init.sh.tftpl", {
    admin_username       = var.admin_username
    repo_url             = var.repo_url
    repo_branch          = var.repo_branch
    api_domain           = local.api_domain
    frontend_base_url    = var.frontend_base_url
    cors_allowed_origins = var.cors_allowed_origins
    db_password          = var.db_password
    jwt_secret           = var.jwt_secret
    spring_mail_username = var.spring_mail_username
    spring_mail_password = var.spring_mail_password
  }))
}
