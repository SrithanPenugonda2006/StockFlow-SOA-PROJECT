-- ============================================================================
-- STOCKFLOW COMPLETE DEMO DATA SEED SCRIPT
-- ============================================================================
-- Idempotent SQL script for populating realistic, connected demo data
-- across all four StockFlow microservices databases.
-- Password for all demo accounts: password123
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. AUTH SERVICE DATABASE (omnistock_auth)
-- ----------------------------------------------------------------------------
\connect omnistock_auth

-- Seed Organization if not exists
INSERT INTO organizations (id, name, code, status)
VALUES (1, 'StockFlow Global Enterprises', 'ORG-GLOBAL', 'ACTIVE')
ON CONFLICT (code) DO NOTHING;

-- Seed Demo Users
-- BCrypt hash for "password123": $2b$10$lJFL2MVjl62X6dvjmsJ.BesK7WCk84FgPjMLQNoH5de1LqRs6w/2C
INSERT INTO users (username, email, is_email_verified, password_hash, role, status, organization_id, full_name, phone, must_change_password)
VALUES
('demo_admin', 'demo.admin@stockflow.local', true, '$2b$10$lJFL2MVjl62X6dvjmsJ.BesK7WCk84FgPjMLQNoH5de1LqRs6w/2C', 'ADMIN', 'ACTIVE', 1, 'Demo Administrator', '+91 9876543210', false),
('demo_manager', 'demo.manager@stockflow.local', true, '$2b$10$lJFL2MVjl62X6dvjmsJ.BesK7WCk84FgPjMLQNoH5de1LqRs6w/2C', 'MANAGER', 'ACTIVE', 1, 'Vijayawada Regional Manager', '+91 9876543211', false),
('demo_customer', 'demo.customer@stockflow.local', true, '$2b$10$lJFL2MVjl62X6dvjmsJ.BesK7WCk84FgPjMLQNoH5de1LqRs6w/2C', 'CUSTOMER', 'ACTIVE', 1, 'Suresh Reddy (Retail Customer)', '+91 9876543212', false)
ON CONFLICT (username) DO UPDATE SET
  password_hash = EXCLUDED.password_hash,
  role = EXCLUDED.role,
  email = EXCLUDED.email,
  is_email_verified = true,
  must_change_password = false;

-- Assign Demo Manager to Warehouses 1, 2, and 3
INSERT INTO user_warehouses (user_id, warehouse_id)
SELECT u.id, w.wid FROM users u CROSS JOIN (VALUES (1), (2), (3)) AS w(wid)
WHERE u.username = 'demo_manager'
ON CONFLICT DO NOTHING;

-- ----------------------------------------------------------------------------
-- 2. PRODUCT SERVICE DATABASE (omnistock_product)
-- ----------------------------------------------------------------------------
\connect omnistock_product

-- 10 Categories
INSERT INTO categories (name, description) VALUES
('Electronics', 'Consumer electronic devices, gadgets, and components'),
('Computers & Accessories', 'Desktops, laptops, peripherals, keyboards, and mice'),
('Mobile Accessories', 'Chargers, cables, power banks, and smartphone add-ons'),
('Office Supplies', 'Ergonomic furniture, paper products, and desk accessories'),
('Home Appliances', 'Domestic electric appliances, purifiers, and blenders'),
('Networking Equipment', 'Routers, switches, access points, and LAN cables'),
('Storage Devices', 'Solid-state drives, hard drives, and flash memory'),
('Smart Devices', 'IoT sensors, smart lighting, and connected home automation'),
('Audio & Visual', 'Headphones, microphones, speakers, and streaming equipment'),
('Gaming & Peripherals', 'High-performance gaming monitors, headsets, and mechanical decks')
ON CONFLICT (name) DO NOTHING;

-- 12 Brands
INSERT INTO brands (name, country, status, description) VALUES
('Apple', 'United States', 'ACTIVE', 'Premium consumer electronics, computing, and mobile devices'),
('Samsung', 'South Korea', 'ACTIVE', 'Global leader in displays, flash memory, and smart appliances'),
('Dell', 'United States', 'ACTIVE', 'Enterprise workstations, business monitors, and PC hardware'),
('HP', 'United States', 'ACTIVE', 'Computing hardware, color laser printers, and office peripherals'),
('Lenovo', 'China', 'ACTIVE', 'Leading manufacturer of business laptops, monitors, and hubs'),
('Logitech', 'Switzerland', 'ACTIVE', 'World-class ergonomic input peripherals and conferencing devices'),
('Sony', 'Japan', 'ACTIVE', 'Audio acoustics, pro audio headphones, and image sensors'),
('TP-Link', 'China', 'ACTIVE', 'High-speed wireless routers, PoE switches, and network gear'),
('SanDisk', 'United States', 'ACTIVE', 'Ultra-fast flash storage, NVMe portable drives, and SD cards'),
('Philips', 'Netherlands', 'ACTIVE', 'Innovative personal care, smart lighting, and small home appliances'),
('Corsair', 'United States', 'ACTIVE', 'High-performance mechanical keyboards, power supplies, and gaming gear'),
('ASUS', 'Taiwan', 'ACTIVE', 'Gaming monitors, motherboards, and cutting-edge Wi-Fi routers')
ON CONFLICT (name) DO NOTHING;

-- 30 Products
INSERT INTO products (name, sku, category, brand, price, unit_cost, barcode, description) VALUES
('Wireless Ergonomic Mouse', 'DEMO-SKU-001', 'Computers & Accessories', 'Logitech', 1499.00, 850.00, '890123456001', 'High-precision wireless optical mouse with ergonomic thumb rest and dual Bluetooth/USB receiver connectivity.'),
('Mechanical Gaming Keyboard', 'DEMO-SKU-002', 'Gaming & Peripherals', 'Corsair', 4999.00, 2800.00, '890123456002', 'RGB backlit mechanical keyboard with tactile blue switches and aircraft-grade aluminum alloy top plate.'),
('7-in-1 USB-C Hub Multiport', 'DEMO-SKU-003', 'Computers & Accessories', 'Lenovo', 2499.00, 1300.00, '890123456003', 'Compact aluminum USB Type-C hub featuring 4K HDMI, 100W Power Delivery, SD reader, and 3x USB 3.0 ports.'),
('Aluminum Ergonomic Laptop Stand', 'DEMO-SKU-004', 'Office Supplies', 'Logitech', 1299.00, 650.00, '890123456004', 'Foldable heat-dissipating anodized aluminum stand supporting laptops up to 17 inches.'),
('Portable Bluetooth 5.3 Speaker', 'DEMO-SKU-005', 'Audio & Visual', 'Sony', 3499.00, 1950.00, '890123456005', 'IPX7 waterproof wireless speaker delivering punchy deep bass and 16-hour continuous battery life.'),
('27-inch 4K UHD IPS Monitor', 'DEMO-SKU-006', 'Computers & Accessories', 'Dell', 28999.00, 19500.00, '890123456006', 'Professional 4K UHD display with 99% sRGB color gamut, HDR400, and USB-C 65W charging.'),
('Ultra-Slim Wireless Keyboard', 'DEMO-SKU-007', 'Computers & Accessories', 'Logitech', 2199.00, 1200.00, '890123456007', 'Scissor-switch slim keyboard supporting seamless multi-device switching across Windows, Mac, and iPad.'),
('1TB Portable External NVMe SSD', 'DEMO-SKU-008', 'Storage Devices', 'SanDisk', 7999.00, 4800.00, '890123456008', 'Rugged, water-resistant solid-state drive with 1050MB/s read speeds and drop protection.'),
('128GB Ultra Dual Flash Drive', 'DEMO-SKU-009', 'Storage Devices', 'SanDisk', 999.00, 520.00, '890123456009', 'Reversible USB Type-C and traditional USB Type-A connector flash drive for instant file transfers.'),
('AX3000 Dual-Band Wi-Fi 6 Router', 'DEMO-SKU-010', 'Networking Equipment', 'TP-Link', 4499.00, 2600.00, '890123456010', 'Next-gen Gigabit Wi-Fi 6 wireless router with 4 high-gain antennas and beamforming technology.'),
('1080p FHD Pro Streaming Webcam', 'DEMO-SKU-011', 'Computers & Accessories', 'Logitech', 3899.00, 2100.00, '890123456011', 'Full HD 1080p autofocus webcam with dual omnidirectional stereo microphones and privacy shutter.'),
('20000mAh 65W PD Fast Power Bank', 'DEMO-SKU-012', 'Mobile Accessories', 'Samsung', 2999.00, 1600.00, '890123456012', 'High-capacity dual USB-C battery pack capable of emergency laptop charging and rapid phone top-ups.'),
('65W GaN Dual-Port Fast Wall Charger', 'DEMO-SKU-013', 'Mobile Accessories', 'Samsung', 1899.00, 950.00, '890123456013', 'Miniaturized Gallium Nitride (GaN) fast charger with intelligent power allocation.'),
('Braided High-Speed HDMI 2.1 Cable 2M', 'DEMO-SKU-014', 'Electronics', 'Sony', 699.00, 280.00, '890123456014', 'Certified Ultra High Speed 48Gbps HDMI cable supporting 8K@60Hz, 4K@120Hz, and Dynamic HDR.'),
('Ergonomic High-Back Office Chair', 'DEMO-SKU-015', 'Office Supplies', 'Logitech', 14999.00, 8900.00, '890123456015', 'Breathable mesh executive desk chair with adjustable 3D armrests and dynamic lumbar support.'),
('All-in-One Wireless Color Inkjet Printer', 'DEMO-SKU-016', 'Computers & Accessories', 'HP', 11499.00, 7200.00, '890123456016', 'Smart color multifunction printer with automatic duplex printing, scanner, and mobile app support.'),
('High-Yield Black Ink Cartridge', 'DEMO-SKU-017', 'Office Supplies', 'HP', 1599.00, 780.00, '890123456017', 'Original high-capacity black pigment ink cartridge yielding up to 1,200 crisp business pages.'),
('Smart LED Desk Lamp with Dimming', 'DEMO-SKU-018', 'Smart Devices', 'Philips', 1899.00, 950.00, '890123456018', 'Flicker-free eye-care desk lamp with adjustable color temperatures and touch slider control.'),
('Active Noise-Cancelling Headphones', 'DEMO-SKU-019', 'Audio & Visual', 'Sony', 18999.00, 11500.00, '890123456019', 'Industry-leading noise cancelling wireless headphones with 30-hour battery life and LDAC audio.'),
('1000W Heavy-Duty Electric Blender', 'DEMO-SKU-020', 'Home Appliances', 'Philips', 3899.00, 2100.00, '890123456020', 'Pro-grade glass jar blender with 6 stainless steel serrated blades and pulse control.'),
('Smart Air Purifier with HEPA Filter', 'DEMO-SKU-021', 'Home Appliances', 'Philips', 12499.00, 7800.00, '890123456021', 'Real-time air quality display with true HEPA filtration capturing 99.97% of airborne particulate matter.'),
('Robotic Vacuum Cleaner with Smart Mop', 'DEMO-SKU-022', 'Smart Devices', 'Samsung', 24999.00, 15800.00, '890123456022', 'LiDAR laser navigation robot vacuum with automated mopping pressure and mobile map control.'),
('32-inch Curved 165Hz Gaming Monitor', 'DEMO-SKU-023', 'Gaming & Peripherals', 'ASUS', 22999.00, 15200.00, '890123456023', '1500R curved fast VA panel with 1ms response time, FreeSync Premium, and display HDR support.'),
('7.1 Surround Sound Gaming Headset', 'DEMO-SKU-024', 'Gaming & Peripherals', 'Corsair', 4599.00, 2600.00, '890123456024', 'Memory foam earcups with custom-tuned 50mm neodymium audio drivers and detachable broadcast mic.'),
('500GB PCIe 4.0 NVMe M.2 Internal SSD', 'DEMO-SKU-025', 'Storage Devices', 'Samsung', 4299.00, 2500.00, '890123456025', 'Blazing-fast internal PC storage delivering sequential read speeds up to 6900MB/s.'),
('8-Port Gigabit Desktop Network Switch', 'DEMO-SKU-026', 'Networking Equipment', 'TP-Link', 1699.00, 850.00, '890123456026', 'Sturdy metal casing unmanaged network switch with plug-and-play setup and energy-efficient design.'),
('MagSafe Magnetic Fast Wireless Car Mount', 'DEMO-SKU-027', 'Mobile Accessories', 'Apple', 2799.00, 1400.00, '890123456027', 'Strong magnetic air vent car charger providing steady 15W Qi wireless top-ups on the road.'),
('Studio USB Condenser Podcast Mic', 'DEMO-SKU-028', 'Audio & Visual', 'Sony', 6499.00, 3700.00, '890123456028', 'Studio-quality cardioid USB microphone with zero-latency headphone monitoring and gain dial.'),
('Smart 360 Pan/Tilt Home Security Camera', 'DEMO-SKU-029', 'Smart Devices', 'TP-Link', 2299.00, 1200.00, '890123456029', '2K QHD indoor security camera with two-way audio, motion tracking, and night vision.'),
('Smart Plug with Real-Time Energy Monitor', 'DEMO-SKU-030', 'Smart Devices', 'TP-Link', 899.00, 420.00, '890123456030', 'Wi-Fi smart socket enabling scheduled automation, voice assistant control, and wattage tracking.')
ON CONFLICT (sku) DO NOTHING;

-- ----------------------------------------------------------------------------
-- 3. INVENTORY SERVICE DATABASE (omnistock_inventory)
-- ----------------------------------------------------------------------------
\connect omnistock_inventory

-- 3 Real Warehouses
INSERT INTO warehouses (id, code, name, location, city, state, country, address, total_capacity, occupied_capacity, status) VALUES
(1, 'DEMO-WH-001', 'Vijayawada Central Warehouse', 'Vijayawada', 'Vijayawada', 'Andhra Pradesh', 'India', 'Plot 42, Auto Nagar Industrial Estate, Vijayawada 520007', 50000, 34200, 'ACTIVE'),
(2, 'DEMO-WH-002', 'Guntur Distribution Center', 'Guntur', 'Guntur', 'Andhra Pradesh', 'India', 'NH-16 Logistics Park, Near Mirchi Yard, Guntur 522004', 30000, 13500, 'ACTIVE'),
(3, 'DEMO-WH-003', 'Hyderabad Regional Warehouse', 'Hyderabad', 'Hyderabad', 'Telangana', 'India', 'Survey 108, Shamshabad Cargo Zone, Hyderabad 500108', 60000, 49200, 'ACTIVE')
ON CONFLICT (id) DO UPDATE SET
  code = EXCLUDED.code,
  name = EXCLUDED.name,
  location = EXCLUDED.location,
  city = EXCLUDED.city,
  state = EXCLUDED.state,
  country = EXCLUDED.country,
  address = EXCLUDED.address,
  total_capacity = EXCLUDED.total_capacity,
  occupied_capacity = EXCLUDED.occupied_capacity,
  status = EXCLUDED.status;

SELECT setval('warehouses_id_seq', (SELECT COALESCE(MAX(id), 1) FROM warehouses));

-- 6 Suppliers
INSERT INTO suppliers (id, code, name, contact_name, email, phone, address, rating, status) VALUES
(1, 'SUP-001', 'TechSource Global Distributors', 'Vikram Malhotra', 'vikram@techsource-global.in', '+91 9811223344', 'Tower B, Cyber Gateway, HITEC City, Hyderabad', 4.90, 'ACTIVE'),
(2, 'SUP-002', 'DigitalHub Apex Supplies', 'Ananya Deshmukh', 'ananya@digitalhub.co.in', '+91 9822334455', 'Plot 18, Electronic City Phase 1, Bengaluru', 4.80, 'ACTIVE'),
(3, 'SUP-003', 'South India Electronics Syndicate', 'M. Ramanathan', 'ramanathan@sielectronics.com', '+91 9833445566', '74 Anna Salai Commercial Corridor, Chennai', 4.75, 'ACTIVE'),
(4, 'SUP-004', 'Prime Office Solutions Ltd', 'Rajesh Kulkarni', 'rajesh@primeoffice.in', '+91 9844556677', 'Indiabulls Finance Centre, Senapati Bapat Marg, Mumbai', 4.60, 'ACTIVE'),
(5, 'SUP-005', 'Metro Components & Logistics', 'Sneha Singhal', 'sneha@metrocomponents.in', '+91 9855667788', 'Sector 62 Industrial Area, Noida, NCR', 4.85, 'ACTIVE'),
(6, 'SUP-006', 'CyberCore Peripherals India', 'P. K. Venkatesh', 'venkatesh@cybercore.in', '+91 9866778899', 'MG Road Commercial Complex, Vijayawada', 4.95, 'ACTIVE')
ON CONFLICT (code) DO NOTHING;

SELECT setval('suppliers_id_seq', (SELECT COALESCE(MAX(id), 1) FROM suppliers));

-- Seed Inventory for Products (IDs 1-30) across Warehouses (IDs 1-3)
-- Mix of High Stock, Normal Stock, Low Stock (<= 25), and Out of Stock (0)
INSERT INTO inventory (product_id, warehouse_id, quantity, reserved_quantity, version) VALUES
-- Product 1: Wireless Ergonomic Mouse (Normal Stock)
(1, 1, 140, 10, 0),
(1, 2, 85, 5, 0),
(1, 3, 60, 0, 0),
-- Product 2: Mechanical Gaming Keyboard (Normal Stock)
(2, 1, 95, 8, 0),
(2, 2, 45, 0, 0),
(2, 3, 35, 2, 0),
-- Product 3: 7-in-1 USB-C Hub (Normal Stock)
(3, 1, 110, 12, 0),
(3, 2, 70, 4, 0),
(3, 3, 50, 0, 0),
-- Product 4: Aluminum Laptop Stand (Normal Stock)
(4, 1, 120, 0, 0),
(4, 2, 65, 0, 0),
-- Product 5: Portable Bluetooth Speaker (Normal Stock)
(5, 1, 80, 5, 0),
(5, 3, 40, 0, 0),
-- Product 6: 27-inch 4K UHD Monitor (Normal Stock)
(6, 1, 30, 2, 0),
(6, 3, 28, 1, 0),
-- Product 7: Ultra-Slim Wireless Keyboard (Normal Stock)
(7, 1, 85, 0, 0),
(7, 2, 40, 0, 0),
-- Product 8: 1TB Portable External SSD (Normal Stock)
(8, 1, 65, 3, 0),
(8, 3, 45, 0, 0),
-- Product 9: 128GB Flash Drive (High Stock)
(9, 1, 250, 20, 0),
(9, 2, 180, 10, 0),
(9, 3, 120, 0, 0),
-- Product 10: Wi-Fi 6 Router (Normal Stock)
(10, 1, 75, 4, 0),
(10, 2, 35, 0, 0),
-- Product 11: 1080p FHD Webcam (LOW STOCK <= 25)
(11, 1, 12, 0, 0),
(11, 2, 8, 0, 0),
-- Product 12: 20000mAh Power Bank (Normal Stock)
(12, 1, 90, 6, 0),
(12, 3, 55, 0, 0),
-- Product 13: 65W GaN Charger (Normal Stock)
(13, 1, 115, 0, 0),
(13, 2, 60, 0, 0),
-- Product 14: HDMI 2.1 Cable (High Stock)
(14, 1, 280, 15, 0),
(14, 2, 150, 0, 0),
-- Product 15: Ergonomic Office Chair (LOW STOCK <= 25)
(15, 1, 14, 2, 0),
(15, 3, 9, 0, 0),
-- Product 16: Color Inkjet Printer (LOW STOCK <= 25)
(16, 1, 10, 1, 0),
(16, 2, 6, 0, 0),
-- Product 17: Black Ink Cartridge (Normal Stock)
(17, 1, 160, 10, 0),
(17, 2, 80, 0, 0),
-- Product 18: Smart LED Desk Lamp (Normal Stock)
(18, 1, 70, 0, 0),
(18, 3, 45, 0, 0),
-- Product 19: Noise-Cancelling Headphones (LOW STOCK <= 25)
(19, 1, 15, 2, 0),
(19, 3, 8, 0, 0),
-- Product 20: Electric Blender (Normal Stock)
(20, 1, 50, 0, 0),
(20, 2, 30, 0, 0),
-- Product 21: Smart Air Purifier (LOW STOCK <= 25)
(21, 1, 11, 1, 0),
(21, 3, 7, 0, 0),
-- Product 22: Robotic Vacuum Cleaner (LOW STOCK <= 25)
(22, 1, 8, 0, 0),
(22, 3, 5, 0, 0),
-- Product 23: 32-inch Gaming Monitor (Normal Stock)
(23, 1, 32, 0, 0),
(23, 3, 22, 0, 0),
-- Product 24: Gaming Headset 7.1 (Normal Stock)
(24, 1, 60, 4, 0),
(24, 2, 35, 0, 0),
-- Product 25: 500GB NVMe SSD (Normal Stock)
(25, 1, 75, 5, 0),
(25, 3, 40, 0, 0),
-- Product 26: 8-Port Desktop Switch (Normal Stock)
(26, 1, 85, 0, 0),
(26, 2, 45, 0, 0),
-- Product 27: MagSafe Car Mount (Normal Stock)
(27, 1, 95, 0, 0),
(27, 3, 50, 0, 0),
-- Product 28: USB Condenser Podcast Mic (LOW STOCK <= 25)
(28, 1, 14, 0, 0),
(28, 3, 9, 0, 0),
-- Product 29: 360 Security Camera (Normal Stock)
(29, 1, 105, 8, 0),
(29, 2, 55, 0, 0),
-- Product 30: Smart Plug Energy Monitor (OUT OF STOCK in WH2, Low in WH1)
(30, 1, 18, 0, 0),
(30, 2, 0, 0, 0)
ON CONFLICT (product_id, warehouse_id) DO UPDATE SET
  quantity = EXCLUDED.quantity,
  reserved_quantity = EXCLUDED.reserved_quantity;

-- Batches for Traceability
INSERT INTO batches (batch_number, serial_number, product_id, warehouse_id, quantity, mfg_date, expiry_date, status) VALUES
('BATCH-2026-A1', 'SN-LOG-9001', 1, 1, 140, '2026-01-15', '2029-01-15', 'VALID'),
('BATCH-2026-A2', 'SN-COR-9002', 2, 1, 95, '2026-02-10', '2029-02-10', 'VALID'),
('BATCH-2026-A3', 'SN-SAN-9003', 8, 1, 65, '2026-03-01', '2029-03-01', 'VALID'),
('BATCH-2026-A4', 'SN-TPL-9004', 10, 1, 75, '2026-01-20', '2029-01-20', 'VALID'),
('BATCH-2026-A5', 'SN-SAM-9005', 12, 1, 90, '2026-02-28', '2028-02-28', 'VALID'),
('BATCH-2026-A6', 'SN-SON-9006', 19, 1, 15, '2026-03-15', '2029-03-15', 'VALID'),
('BATCH-2026-A7', 'SN-PHI-9007', 21, 1, 11, '2026-02-05', '2028-02-05', 'VALID'),
('BATCH-2026-A8', 'SN-TPL-9008', 29, 1, 105, '2026-03-20', '2029-03-20', 'VALID')
ON CONFLICT (batch_number) DO NOTHING;

-- 4 Stock Transfers
INSERT INTO stock_transfers (source_warehouse_id, destination_warehouse_id, product_id, quantity, status, requested_by, approved_by, notes) VALUES
(1, 2, 1, 20, 'RECEIVED', 'demo_manager', 'demo_admin', 'Routine replenishment from Vijayawada Central to Guntur Distribution Center'),
(3, 1, 3, 15, 'DISPATCHED', 'demo_manager', 'demo_admin', 'Transit balancing of USB-C Multiport hubs to Vijayawada Central'),
(1, 2, 9, 30, 'APPROVED', 'demo_manager', 'demo_admin', 'High-speed flash drive stock balancing awaiting road dispatch'),
(3, 2, 10, 10, 'REQUESTED', 'demo_manager', NULL, 'Urgent router allocation requested for coastal Guntur logistics')
ON CONFLICT DO NOTHING;

-- 3 Purchase Orders
INSERT INTO purchase_orders (id, po_number, supplier_id, warehouse_id, total_amount, status, created_by, expected_delivery_date) VALUES
(1, 'PO-2026-001', 1, 1, 85000.00, 'FULLY_RECEIVED', 'demo_manager', '2026-04-10'),
(2, 'PO-2026-002', 2, 2, 52000.00, 'APPROVED', 'demo_manager', '2026-05-01'),
(3, 'PO-2026-003', 3, 3, 38500.00, 'DRAFT', 'demo_manager', '2026-05-15')
ON CONFLICT (po_number) DO NOTHING;

SELECT setval('purchase_orders_id_seq', (SELECT COALESCE(MAX(id), 1) FROM purchase_orders));

INSERT INTO purchase_order_items (purchase_order_id, product_id, quantity, received_quantity, unit_cost) VALUES
(1, 1, 100, 100, 850.00),
(2, 2, 20, 0, 2600.00),
(3, 5, 20, 0, 1925.00)
ON CONFLICT DO NOTHING;

-- 36 Historical Inventory Transactions (Distributed over past weeks)
INSERT INTO inventory_transactions (product_id, warehouse_id, transaction_type, quantity, previous_quantity, new_quantity, reason, reference_id, performed_by, timestamp) VALUES
(1, 1, 'RESTOCK', 100, 40, 140, 'Consignment inbound from TechSource Global', 'PO-2026-001', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '25 days'),
(1, 1, 'TRANSFER_OUT', 20, 140, 120, 'Dispatched to Guntur Distribution Hub', 'TR-001', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '22 days'),
(1, 2, 'TRANSFER_IN', 20, 65, 85, 'Received transfer consignment from Vijayawada', 'TR-001', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '21 days'),
(2, 1, 'RESTOCK', 50, 45, 95, 'Supplier Restock: Corsair Mechanical Gaming Keyboard', 'SUP-COR-441', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '20 days'),
(3, 1, 'RESTOCK', 80, 30, 110, 'Inbound freight delivery: USB-C Hub 7-in-1', 'SUP-LEN-882', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '19 days'),
(3, 3, 'TRANSFER_OUT', 15, 65, 50, 'Inter-warehouse transit dispatch', 'TR-002', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '18 days'),
(4, 1, 'RESTOCK', 70, 50, 120, 'Stock replenishment: Aluminum Laptop Stand', 'WH-RESTOCK', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '17 days'),
(5, 1, 'RESTOCK', 50, 30, 80, 'Sony acoustics batch arrival', 'SONY-AIR-10', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '16 days'),
(6, 1, 'DISPATCH', 2, 32, 30, 'Enterprise client direct fulfillment order #1001', 'ORD-1001', 'demo_admin', CURRENT_TIMESTAMP - INTERVAL '15 days'),
(7, 1, 'RESTOCK', 50, 35, 85, 'Logitech ultra-slim peripherals batch', 'LOG-882', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '14 days'),
(8, 1, 'RESTOCK', 40, 25, 65, 'High-speed storage shipment inbound', 'SAN-EXT-1', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '14 days'),
(9, 1, 'RESTOCK', 150, 100, 250, 'Bulk flash memory pallet intake', 'SAN-BLK-9', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '13 days'),
(9, 2, 'RESTOCK', 100, 80, 180, 'Guntur sub-depot stocking', 'SAN-BLK-10', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '12 days'),
(10, 1, 'RESTOCK', 45, 30, 75, 'Wi-Fi 6 enterprise router shipment', 'TPL-AX-3000', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '11 days'),
(11, 1, 'DISPATCH', 8, 20, 12, 'Webcam fulfillment batch dispatch', 'ORD-1002', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '10 days'),
(12, 1, 'RESTOCK', 50, 40, 90, 'Samsung fast charge battery packs received', 'SAM-PWR-65', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '9 days'),
(13, 1, 'RESTOCK', 65, 50, 115, 'GaN wall adapters stock intake', 'SAM-GAN-2', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '9 days'),
(14, 1, 'RESTOCK', 180, 100, 280, 'High-volume HDMI cable pallet restock', 'SONY-CAB-4K', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '8 days'),
(15, 1, 'RESERVATION', 2, 14, 12, 'Order #1003 inventory hold confirmation', 'ORD-1003', 'system_reservation', CURRENT_TIMESTAMP - INTERVAL '7 days'),
(16, 1, 'RESTOCK', 10, 0, 10, 'Color inkjet printer inventory intake', 'HP-PRT-44', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '6 days'),
(17, 1, 'RESTOCK', 100, 60, 160, 'Black ink cartridge high-yield bulk restock', 'HP-INK-XL', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '6 days'),
(18, 1, 'RESTOCK', 40, 30, 70, 'Smart LED desk lamps batch reception', 'PHI-LGT-18', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '5 days'),
(19, 1, 'DISPATCH', 3, 18, 15, 'Retail dispatch: Noise-cancelling headphones', 'ORD-1004', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '5 days'),
(20, 1, 'RESTOCK', 30, 20, 50, 'Philips electric blender intake', 'PHI-BLD-1K', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '4 days'),
(21, 1, 'RECONCILIATION', 1, 12, 11, 'Physical cycle count adjustment (-1 unit variance logged)', 'AUDIT-2026-Q1', 'demo_admin', CURRENT_TIMESTAMP - INTERVAL '4 days'),
(22, 1, 'DISPATCH', 2, 10, 8, 'Robotic vacuum cleaner customer delivery', 'ORD-1005', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '3 days'),
(23, 1, 'RESTOCK', 20, 12, 32, 'ASUS curved gaming monitor shipment intake', 'ASUS-CURV-32', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '3 days'),
(24, 1, 'RESTOCK', 40, 20, 60, 'Surround gaming headset pallet intake', 'COR-AUD-71', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '2 days'),
(25, 1, 'RESTOCK', 45, 30, 75, 'Samsung PCIe 4.0 internal NVMe drive intake', 'SAM-NVME-500', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '2 days'),
(26, 1, 'RESTOCK', 50, 35, 85, 'Desktop network switches batch intake', 'TPL-SW-8P', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '1 day'),
(27, 1, 'RESTOCK', 55, 40, 95, 'MagSafe magnetic car mount restock', 'APL-MAG-VENT', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '1 day'),
(28, 1, 'RESTOCK', 14, 0, 14, 'Studio podcast microphone initial batch intake', 'SONY-MIC-PRO', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '18 hours'),
(29, 1, 'RESTOCK', 60, 45, 105, 'Smart home security camera consignment intake', 'TPL-CAM-360', 'demo_manager', CURRENT_TIMESTAMP - INTERVAL '12 hours'),
(30, 1, 'RECONCILIATION', 2, 20, 18, 'Audited floor count variance reconciliation (-2 units logged)', 'RECON-002', 'demo_admin', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
(1, 1, 'RESERVATION', 2, 140, 138, 'Customer retail checkout pending reservation', 'ORD-1006', 'system_reservation', CURRENT_TIMESTAMP - INTERVAL '2 hours'),
(2, 1, 'RELEASE', 1, 95, 96, 'Cart timeout unreserved stock restoration', 'AUTO-RELEASE', 'system_timeout', CURRENT_TIMESTAMP - INTERVAL '30 minutes')
ON CONFLICT DO NOTHING;

-- ----------------------------------------------------------------------------
-- 4. ORDER SERVICE DATABASE (omnistock_order)
-- ----------------------------------------------------------------------------
\connect omnistock_order

-- 12 Realistic Orders
INSERT INTO orders (id, customer_id, status, total_amount, idempotency_key, created_at, updated_at) VALUES
(1, 'demo_customer', 'DELIVERED', 6498.00, 'IDEMP-DEMO-001', CURRENT_TIMESTAMP - INTERVAL '20 days', CURRENT_TIMESTAMP - INTERVAL '17 days'),
(2, 'demo_customer', 'DELIVERED', 3798.00, 'IDEMP-DEMO-002', CURRENT_TIMESTAMP - INTERVAL '15 days', CURRENT_TIMESTAMP - INTERVAL '12 days'),
(3, 'demo_customer', 'SHIPPED', 3499.00, 'IDEMP-DEMO-003', CURRENT_TIMESTAMP - INTERVAL '6 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
(4, 'demo_customer', 'PROCESSING', 9898.00, 'IDEMP-DEMO-004', CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '1 day'),
(5, 'demo_customer', 'CONFIRMED', 1499.00, 'IDEMP-DEMO-005', CURRENT_TIMESTAMP - INTERVAL '12 hours', CURRENT_TIMESTAMP - INTERVAL '12 hours'),
(6, 'arjun_kumar', 'DELIVERED', 28999.00, 'IDEMP-DEMO-006', CURRENT_TIMESTAMP - INTERVAL '18 days', CURRENT_TIMESTAMP - INTERVAL '14 days'),
(7, 'arjun_kumar', 'SHIPPED', 4999.00, 'IDEMP-DEMO-007', CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '2 days'),
(8, 'priya_sharma', 'DELIVERED', 18999.00, 'IDEMP-DEMO-008', CURRENT_TIMESTAMP - INTERVAL '14 days', CURRENT_TIMESTAMP - INTERVAL '10 days'),
(9, 'priya_sharma', 'CANCELLED', 24999.00, 'IDEMP-DEMO-009', CURRENT_TIMESTAMP - INTERVAL '8 days', CURRENT_TIMESTAMP - INTERVAL '8 days'),
(10, 'rahul_verma', 'DELIVERED', 7999.00, 'IDEMP-DEMO-010', CURRENT_TIMESTAMP - INTERVAL '11 days', CURRENT_TIMESTAMP - INTERVAL '7 days'),
(11, 'rahul_verma', 'CONFIRMED', 4499.00, 'IDEMP-DEMO-011', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day'),
(12, 'Srithan', 'DELIVERED', 1499.00, 'IDEMP-DEMO-012', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '1 day')
ON CONFLICT (id) DO UPDATE SET
  customer_id = EXCLUDED.customer_id,
  status = EXCLUDED.status,
  total_amount = EXCLUDED.total_amount;

SELECT setval('orders_id_seq', (SELECT COALESCE(MAX(id), 1) FROM orders));

-- Order Items
INSERT INTO order_items (order_id, product_id, quantity, price) VALUES
-- Order 1: Wireless Mouse (1499) + Mechanical Keyboard (4999) = 6498
(1, 1, 1, 1499.00),
(1, 2, 1, 4999.00),
-- Order 2: 7-in-1 Hub (2499) + Stand (1299) = 3798
(2, 3, 1, 2499.00),
(2, 4, 1, 1299.00),
-- Order 3: Bluetooth Speaker (3499) = 3499
(3, 5, 1, 3499.00),
-- Order 4: 1TB SSD (7999) + GaN Charger (1899) = 9898
(4, 8, 1, 7999.00),
(4, 13, 1, 1899.00),
-- Order 5: Wireless Ergonomic Mouse (1499) = 1499
(5, 1, 1, 1499.00),
-- Order 6: 27-inch 4K Monitor (28999) = 28999
(6, 6, 1, 28999.00),
-- Order 7: Mechanical Keyboard (4999) = 4999
(7, 2, 1, 4999.00),
-- Order 8: Noise-Cancelling Headphones (18999) = 18999
(8, 19, 1, 18999.00),
-- Order 9: Robotic Vacuum Cleaner (24999) = 24999
(9, 22, 1, 24999.00),
-- Order 10: 1TB Portable SSD (7999) = 7999
(10, 8, 1, 7999.00),
-- Order 11: Wi-Fi 6 Router (4499) = 4499
(11, 10, 1, 4499.00),
-- Order 12: Wireless Ergonomic Mouse (1499) = 1499
(12, 1, 1, 1499.00)
ON CONFLICT DO NOTHING;

SELECT setval('order_items_id_seq', (SELECT COALESCE(MAX(id), 1) FROM order_items));
