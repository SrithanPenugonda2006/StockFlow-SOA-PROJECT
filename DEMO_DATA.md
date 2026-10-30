# StockFlow — Connected Demo Dataset Documentation

> [!IMPORTANT]
> **LOCAL / DEVELOPMENT DEMO ONLY**
> The credentials and seed records documented here are intended strictly for local development, academic review, and end-to-end system demonstrations. Never use default demo passwords in production environments.

---

## 1. Overview & Entity Graph

The StockFlow demo dataset provides a fully connected, realistic PostgreSQL data graph spanning all 4 microservice databases (`omnistock_auth`, `omnistock_product`, `omnistock_inventory`, `omnistock_order`). Every record is cross-referenced by real entity IDs across services.

```mermaid
graph TD
    User[Auth Users] -->|Role Context| Dashboard[Dashboard / Analytics]
    Category[12 Categories] --> Product[30 Products]
    Brand[12 Brands] --> Product
    Product --> Inventory[64 Inventory Records]
    Warehouse[4 Warehouses] --> Inventory
    Supplier[6 Suppliers] --> PO[3 Purchase Orders]
    Warehouse --> PO
    Product --> Batches[8 Inventory Batches]
    Warehouse --> Batches
    Warehouse --> Transfers[4 Stock Transfers]
    Product --> OrderItems[30 Order Items]
    OrderItems --> Orders[12 Customer Orders]
    Inventory --> Transactions[72 Stock Transactions]
```

---

## 2. Demo User Accounts

| Username | Password | Role | Description / Permissions |
|:---|:---|:---|:---|
| `demo_admin` | `password123` | **ADMIN** | Full system administration, user management, warehouse assignments, system settings, global operational visibility. |
| `demo_manager` | `password123` | **MANAGER** | Warehouse operations, stock movements (IN/OUT/ADJUST), transfers, reconciliation, batch tracking, procurement. |
| `demo_customer` | `password123` | **CUSTOMER** | E-commerce catalog browsing, real-time search, cart management, checkout, order history and tracking. |

*(All passwords hashed using standard BCrypt cost factor 10)*.

---

## 3. Seeded Entities Summary

### Categories (12)
1. **Electronics** (Consumer electronics and gadgets)
2. **Computers & Laptops** (Desktop PCs, notebooks, and workstations)
3. **Mobile & Tablets** (Smartphones, tablets, and e-readers)
4. **Audio & Sound** (Headphones, speakers, and microphones)
5. **Wearables & Watches** (Smart bands, smartwatches, and fitness trackers)
6. **Office Equipment** (Printers, scanners, projectors, and shredders)
7. **Storage & Memory** (SSDs, HDDs, USB flash drives, and SD cards)
8. **Gaming & Consoles** (Gaming peripherals, consoles, and accessories)
9. **Networking & Smart Home** (Routers, mesh Wi-Fi, switches, and smart IoT)
10. **Photography** (Cameras, lenses, gimbals, and studio lighting)
11. **Power & Charging** (Power banks, GaN chargers, cables, and UPS)
12. **Accessories** (Bags, sleeves, stands, ergonomic docks, and cables)

### Brands (12)
- **LogiTech** (Computer peripherals and accessories)
- **Dell** (Enterprise computing and displays)
- **Samsung** (Semiconductors, mobile devices, and displays)
- **Sony** (Audio equipment, cameras, and gaming)
- **Apple** (Premium consumer electronics and computing)
- **HP** (Laptops, enterprise workstations, and printers)
- **SanDisk** (Flash storage solutions and portable SSDs)
- **Razer** (High-performance gaming hardware)
- **TP-Link** (Networking hardware and smart home devices)
- **Canon** (Imaging and optical products)
- **Anker** (Charging technology and portable power)
- **SteelSeries** (Esports-grade gaming peripherals)

### Products (30 Products)
- Real SKUs (e.g., `TECH-KB-001`, `TECH-MON-002`, `STOR-SSD-010`)
- Valid EAN-13 barcodes
- Realistic pricing in Indian Rupees (**₹299** to **₹84,999**)
- Configured reorder levels and safety stocks

### Warehouses (4 Warehouses)
1. **WH-001: Central Distribution Hub - Bengaluru**
   - Address: Electronic City Phase 1, Hosur Road, Bengaluru, Karnataka 560100
   - Capacity: 50,000 units
   - Current Stock: 34,200 units (**68.4% utilization**)
   - Manager: `demo_manager`
2. **WH-002: West Region Logistics - Mumbai**
   - Address: MIDC Industrial Area, Turbhe, Navi Mumbai, Maharashtra 400705
   - Capacity: 35,000 units
   - Current Stock: 15,750 units (**45.0% utilization**)
   - Manager: `demo_manager`
3. **WH-003: North Express Fulfillment - Delhi NCR**
   - Address: Sector 37 Industrial Estate, Pace City II, Gurugram, Haryana 122001
   - Capacity: 40,000 units
   - Current Stock: 32,800 units (**82.0% utilization**)
   - Manager: `demo_manager`
4. **WH-004: South Coastal Depot - Chennai**
   - Address: SIPCOT Industrial Park, Sriperumbudur, Tamil Nadu 602105
   - Capacity: 25,000 units
   - Current Stock: 0 units (**0% utilization** — clean state for testing transfers/inward allocations)

### Suppliers (6)
1. **Apex Tech Components** (Bengaluru, Karnataka)
2. **Global Micro Devices** (Hyderabad, Telangana)
3. **Bharat Electronics Supply** (Mumbai, Maharashtra)
4. **Pacific Silicon Ltd** (Gurugram, Haryana)
5. **Matrix Hardware Corp** (Chennai, Tamil Nadu)
6. **Premier Logistics & Parts** (Pune, Maharashtra)

### Inventory & Stock Movements
- **64 Inventory Records**: Normal stock, low stock (`<= 25`), and out-of-stock items for validation.
- **8 Batches**: Real lot numbers (e.g., `BATCH-2026-A1`) with future expiry dates (2027–2028).
- **4 Stock Transfers**: Unique tracking IDs (`TR-DEMO-001` through `TR-DEMO-004`) between warehouses.
- **3 Purchase Orders**: Procurement orders (`PO-2026-001` to `PO-2026-003`) linked to suppliers.
- **72 Stock Transactions**: Historical audit trail with type `IN`, `OUT`, `ADJUST`, and `TRANSFER`.

### Customer Orders (12 Orders & 30 Line Items)
- Connected to customer `demo_customer` and other active accounts.
- Realistic order progression: `DELIVERED`, `SHIPPED`, `PROCESSING`, and `CONFIRMED`.
- Item prices match product catalog prices in Indian Rupees (`₹`).

---

## 4. Reset & Seed Instructions

### To Seed Demo Data
Run the automated seed script from the project root:
```bash
./BACKEND/scripts/seed_demo_data.sh
```

### To Reset / Clear Demo Data
Run the automated reset script from the project root:
```bash
./BACKEND/scripts/reset_demo_data.sh
```

### Re-seeding via Docker Exec
If running PostgreSQL via Docker:
```bash
docker exec -i omnistock-postgres-auth psql -U omnistock_user -d omnistock_auth < BACKEND/scripts/seed_demo_data.sql
```
