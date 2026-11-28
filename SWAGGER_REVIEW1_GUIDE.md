# StockFlow (OmniStock) — Review 1 Swagger UI & OpenAPI Guide

This guide provides instructions for accessing, testing, and demonstrating StockFlow's microservices APIs during **Review 1: Architecture, Design & Initial Implementation**.

---

## 1. Quick Access: Swagger UI & OpenAPI URLs

All services are fully documented with OpenAPI 3.0 specs and interactive Swagger UI.

### 🌐 Unified Gateway Swagger UI (Recommended for Review 1)
You can test and demonstrate all microservices from a single unified portal through the API Gateway:
- **Unified Swagger UI**: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) (or [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html))
  - Use the **"Select a definition"** dropdown in the top bar to switch between:
    - **Auth Service** (`/v3/api-docs/auth-service`)
    - **Product Service** (`/v3/api-docs/product-service`)
    - **Inventory Service** (`/v3/api-docs/inventory-service`)
    - **Order Service** (`/v3/api-docs/order-service`)
  - All requests executed from the Gateway Swagger UI flow through `localhost:8080`, testing the complete path:
    `Swagger UI -> API Gateway (JWT AuthenticationFilter) -> Eureka LoadBalancer -> Downstream Microservice -> PostgreSQL`.

### 🔌 Direct Microservice Swagger UIs
Each microservice also hosts its own standalone Swagger UI:
| Microservice | Port | Swagger UI URL | Raw OpenAPI JSON |
| :--- | :---: | :--- | :--- |
| **API Gateway** | `8080` | [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) | [http://localhost:8080/v3/api-docs/swagger-config](http://localhost:8080/v3/api-docs/swagger-config) |
| **Auth Service** | `8081` | [http://localhost:8081/swagger-ui/index.html](http://localhost:8081/swagger-ui/index.html) | [http://localhost:8081/v3/api-docs](http://localhost:8081/v3/api-docs) |
| **Product Service** | `8082` | [http://localhost:8082/swagger-ui/index.html](http://localhost:8082/swagger-ui/index.html) | [http://localhost:8082/v3/api-docs](http://localhost:8082/v3/api-docs) |
| **Inventory Service**| `8083` | [http://localhost:8083/swagger-ui/index.html](http://localhost:8083/swagger-ui/index.html) | [http://localhost:8083/v3/api-docs](http://localhost:8083/v3/api-docs) |
| **Order Service** | `8084` | [http://localhost:8084/swagger-ui/index.html](http://localhost:8084/swagger-ui/index.html) | [http://localhost:8084/v3/api-docs](http://localhost:8084/v3/api-docs) |

---

## 2. JWT Authentication in Swagger UI

StockFlow enforces stateless JWT security with role-based access control (RBAC).

### Step 1: Obtain a JWT Token
Open the Swagger UI at [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html):
1. In the top-bar dropdown, select **Auth Service**.
2. Expand `POST /api/auth/login`.
3. Click **Try it out** and enter the credentials:
```json
{
  "username": "admin",
  "password": "password123"
}
```
4. Click **Execute**.
5. Copy the `token` string from the JSON response (e.g. `eyJhbGciOiJIUzI1NiJ9...`).

*(Available default demo users: `admin` / `password123`, `manager` / `password123`, `staff` / `password123`)*

### Step 2: Authorize in Swagger UI
1. Click the green **Authorize** 🔓 button at the top right of the Swagger UI page.
2. In the **Value** field of `BearerAuth (http, Bearer)`, paste the copied JWT token:
   ```text
   eyJhbGciOiJIUzI1NiJ9...
   ```
   *(Note: Because this is configured as an HTTP Bearer scheme, you do not need to type the word `Bearer`; just paste the raw token).*
3. Click **Authorize**, then click **Close**.
4. The lock icon will now appear closed 🔒. All subsequent requests will automatically include the `Authorization: Bearer <token>` header.

---

## 3. Step-by-Step Review 1 CRUD Demonstration

Use the following sequence to demonstrate complete CRUD operations across all services:

### 3.1. Auth Service — User & Role Management
- **GET** `/api/admin/users`
  - Fetches all system users, their verified status, roles (`ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_STAFF`), and warehouse assignments.
- **POST** `/api/auth/register` (Public)
  - Registers a new user:
```json
{
  "username": "demo_reviewer",
  "email": "reviewer@example.com",
  "password": "password123",
  "fullName": "Reviewer Demo",
  "phone": "+1234567890"
}
```

---

### 3.2. Product Service — Product Catalog CRUD
Switch the dropdown to **Product Service**:
1. **CREATE (POST `/api/products`)**:
```json
{
  "name": "Industrial Barcode Scanner X100",
  "description": "High precision wireless 2D barcode scanner with IP65 rating",
  "sku": "SCN-IND-X100",
  "barcode": "890123456099",
  "category": "Electronics",
  "brand": "StockScan",
  "price": 149.99,
  "unitCost": 89.50
}
```
2. **READ (GET `/api/products` & GET `/api/products/{id}`)**:
   - `GET /api/products?page=0&size=10` — returns paginated catalog.
   - `GET /api/products/search?query=Scanner` — search by name/SKU/barcode.
3. **UPDATE (PUT `/api/products/{id}`)**:
   - Updates product details, price, or barcode.
4. **DELETE (DELETE `/api/products/{id}`)**:
   - Deletes product from the catalog.

---

### 3.3. Inventory Service — Stock Management & Warehouse Tracking
Switch the dropdown to **Inventory Service**:
1. **GET `/api/inventory`**:
   - Lists inventory items across all warehouses.
2. **GET `/api/inventory/low-stock`**:
   - Demonstrates automated threshold monitoring (alerts when quantity - reserved <= threshold).
3. **GET `/api/warehouses`**:
   - Lists active warehouses (e.g. WH-MAIN, WH-NORTH) and current capacity metrics.
4. **POST `/api/transfers`**:
   - Initiates an inter-warehouse stock transfer:
```json
{
  "sourceWarehouseId": 1,
  "destinationWarehouseId": 2,
  "productId": 1,
  "quantity": 10,
  "notes": "Rebalancing stock for Review 1 demo"
}
```

---

### 3.4. Order Service — Order Lifecycle & Fulfillment
Switch the dropdown to **Order Service**:
1. **CREATE ORDER (POST `/api/orders`)**:
```json
{
  "customerName": "Acme Retail Corp",
  "customerEmail": "orders@acme.com",
  "shippingAddress": "100 Industrial Parkway, Suite 4",
  "items": [
    {
      "productId": 1,
      "quantity": 2,
      "price": 149.99
    }
  ]
}
```
2. **READ ORDERS (GET `/api/orders` & GET `/api/orders/{id}`)**:
   - Lists order history, item totals, and current status (`PENDING`, `CONFIRMED`, `SHIPPED`).
3. **UPDATE STATUS (PUT `/api/orders/{id}/status?status=CONFIRMED`)**:
   - Transitions order status and triggers inventory updates.

---

## 4. PostgreSQL Database Connection Details (DBeaver / pgAdmin)

StockFlow implements the **Database-per-Service** microservice pattern using 4 isolated PostgreSQL instances:

| Database Profile | Container Name | Host | Port | Database Name | Username | Password |
| :--- | :--- | :---: | :---: | :--- | :---: | :---: |
| **StockFlow Auth DB** | `omnistock-postgres-auth` | `localhost` | `5431` | `omnistock_auth` | `postgres` | `postgres` |
| **StockFlow Product DB** | `omnistock-postgres-product` | `localhost` | `5433` | `omnistock_product` | `postgres` | `postgres` |
| **StockFlow Inventory DB**| `omnistock-postgres-inventory`| `localhost` | `5434` | `omnistock_inventory`| `postgres` | `postgres` |
| **StockFlow Order DB** | `omnistock-postgres-order` | `localhost` | `5435` | `omnistock_order` | `postgres` | `postgres` |

> **Connection Troubleshooting**:
> If DBeaver or pgAdmin shows a red cross on a connection:
> 1. Right-click the connection -> **Edit Connection**.
> 2. Verify the **Port** matches the specific service port above (`5431`, `5433`, `5434`, or `5435`, **NOT** default `5432`).
> 3. Verify the **Username** is `postgres` and **Password** is `postgres`.
> 4. Verify the **Database** matches (`omnistock_auth`, `omnistock_product`, etc.).
> 5. Click **Test Connection** -> Connection will succeed.

---

## 5. Verification & Test Suite Results

Maven build and test suite execution summary:
- **Reactor Modules**: 7 modules (`omnistock-backend`, `eureka-server`, `api-gateway`, `auth-service`, `product-service`, `inventory-service`, `order-service`)
- **Total Tests Executed**: 56 tests
- **Failures / Errors**: 0
- **Build Status**: `SUCCESS`
