# StockFlow Microservices Architecture — Review 2 Implementation Document

## 1. System Architecture Diagram

```
                                  +-----------------------+
                                  |   React + Vite (TS)   |
                                  |    Port: 5173 / 3000   |
                                  +-----------+-----------+
                                              |
                                              | HTTP / REST (JWT Bearer Token)
                                              v
+----------------------------------------------------------------------------------------+
|                               API GATEWAY (Spring Cloud Gateway)                       |
|                                       Port: 8080                                       |
|  - Token Signature Validation (HMAC-SHA256)                                            |
|  - Role & Subject Extraction into X-Auth-User / X-Auth-User-Role                       |
|  - Dynamic Route Discovery via Eureka ('lb://<service-name>')                          |
|  - Centralized Error Handler (503 Service Unavailable, 404 Route Not Found, 401 Auth)  |
+-------------------+-----------------+--------------------+--------------------+--------+
                    |                 |                    |                    |
        +-----------+                 |                    |                    +-----------+
        |                             v                    v                                |
        |                 +-----------------------+-----------------------+                 |
        |                 |   EUREKA DISCOVERY    |   EUREKA DISCOVERY    |                 |
        |                 |        SERVER         |        SERVER         |                 |
        |                 |      Port: 8761       |      Port: 8761       |                 |
        |                 +-----------------------+-----------------------+                 |
        |                             ^                    ^                                |
        v                             |                    |                                v
+------------------+         +--------+---------+ +--------+---------+         +------------------+
|   AUTH-SERVICE   |         | PRODUCT-SERVICE  | |INVENTORY-SERVICE |         |  ORDER-SERVICE   |
|    Port: 8081    |         |    Port: 8082    | |   Port: 8083     |         |   Port: 8084     |
| - Registration   |         | - Products CRUD  | | - Multi-warehouse|         | - Order lifecycle|
| - OTP Verification         | - Categories     | | - Stock tracking |         | - Feign client to|
| - JWT Issuance   |         | - Brands         | | - Inter-WH Xfers |         |   Inventory &    |
| - RBAC (Admin,   |         | - RBAC checks    | | - Stock Reconcile|         |   Product        |
|   Manager, User) |         | - Caffeine Cache | | - Audit logs     |         | - Idempotency    |
+--------+---------+         +--------+---------+ +--------+---------+         +--------+---------+
         |                            |                    |                            |
         v                            v                    v                            v
+------------------+         +------------------+ +------------------+         +------------------+
| PostgreSQL Auth  |         | PostgreSQL Prod  | | PostgreSQL Inv   |         | PostgreSQL Order |
|    Port: 5431    |         |    Port: 5433    | |   Port: 5434     |         |   Port: 5435     |
| (omnistock_auth) |         | (omnistock_prod) | | (omnistock_inv)  |         | (omnistock_order)|
+------------------+         +------------------+ +------------------+         +------------------+
```

---

## 2. Microservices and Service Responsibilities

StockFlow strictly separates business boundaries across 6 autonomous microservices:

1. **`eureka-server` (Port: 8761)**:
   - Central service registry and discovery backbone.
   - Maintains continuous heartbeat monitoring (eviction threshold 85%, renewal interval 30s).
   - Zero hardcoded IP addresses or ports in inter-service communication.

2. **`api-gateway` (Port: 8080)**:
   - Edge reverse proxy and perimeter security gateway.
   - Validates incoming JWT tokens cryptographically before passing downstream.
   - Forwards identity claims via sanitized HTTP headers (`X-Auth-User`, `X-Auth-User-Role`).
   - Translates service outages (`ConnectException`, `ResourceAccessException`, missing instances) into consistent JSON HTTP 503 Service Unavailable responses.

3. **`auth-service` (Port: 8081)**:
   - Owns identity credentials, email OTP flows, password hashing (BCrypt 12 rounds), and session lifecycle.
   - Issues signed HMAC-SHA256 JWT tokens containing `sub`, `role`, `authorities`, `iat`, `exp`.
   - Admin account initialization and user management.

4. **`product-service` (Port: 8082)**:
   - Authoritative catalog owner for Products, Categories, and Brands.
   - Enforces unique SKUs, valid pricing rules (`costPrice <= sellingPrice`), and soft/hard constraints.
   - RBAC enforcement: Public GET access, Manager/Admin creation and updates, Admin-only deletion.

5. **`inventory-service` (Port: 8083)**:
   - Multi-warehouse stock tracking, stock in/out, reservation locks, and physical audit reconciliation.
   - End-to-end multi-state stock transfer workflow: `REQUESTED` -> `APPROVED` -> `DISPATCHED` -> `RECEIVED`.
   - Low-stock alert evaluations based on configurable safety thresholds.

6. **`order-service` (Port: 8084)**:
   - Order intake, idempotency verification, financial totals calculation, and customer order history.
   - Integrates via OpenFeign with `inventory-service` for atomic stock reservation and verification.
   - Manages state transitions (`PENDING` -> `CONFIRMED` / `CANCELLED` / `FAILED`).

---

## 3. Eureka Service Discovery

Each service registers dynamically upon launch using Spring Cloud Netflix Eureka Client:
- `spring.application.name`:
  - `auth-service`
  - `product-service`
  - `inventory-service`
  - `order-service`
  - `api-gateway`
- Registry URL: `http://localhost:8761/eureka` (or `http://eureka-server:8761/eureka` in Docker container network).
- Client health checks enabled (`eureka.client.healthcheck.enabled=true`).
- Instance renewal interval: 10s (fast detection during demo restarts).

### Eureka Failure & Fault Tolerance
- **Service Restart**: A restarted service seamlessly refreshes its lease with Eureka within seconds and receives traffic immediately.
- **Service Outage Isolation**: If `inventory-service` stops, `auth-service` and `product-service` continue running normally without crashing.
- **Circuit Protection**: When a downstream service is down, API Gateway returns a structured JSON 503 rather than dropping the socket or rendering Tomcat/Netty HTML stack traces.

---

## 4. API Gateway Routing & Security

The Gateway uses dynamic load-balanced Eureka routing (`lb://` protocol):

| Path Pattern | Target Microservice | Route URI | Public vs. Protected |
| :--- | :--- | :--- | :--- |
| `/api/auth/**` | `auth-service` | `lb://auth-service` | Public (`/register`, `/login`, `/send-otp`, `/verify-otp`) |
| `/api/products/**` | `product-service` | `lb://product-service` | Public for `GET`, Protected (JWT) for `POST`/`PUT`/`DELETE` |
| `/api/inventory/**` | `inventory-service`| `lb://inventory-service`| Public for warehouse lookup, Protected for stock & transfers |
| `/api/orders/**` | `order-service` | `lb://order-service` | Protected (Customer, Manager, Admin) |
| `/actuator/**` | `api-gateway` | Local Actuator | Public health & liveness probes |

### Gateway Authentication Filter Workflow
1. Request arrives at Gateway port `8080`.
2. `RouteValidator` checks if the URI is on the whitelist (e.g. `/api/auth/**`, `/actuator/**`, public `GET /api/products/**`).
3. If protected:
   - Verifies `Authorization` header exists and starts with `Bearer `. Missing header -> HTTP 401 JSON.
   - Validates cryptographic signature and expiration of JWT using `JwtUtils`. Malformed/expired token -> HTTP 401 JSON.
   - Extracts `username` and `role` from token claims.
   - Mutates downstream request to inject `X-Auth-User: <username>` and `X-Auth-User-Role: <role>`.

---

## 5. JWT Authentication & Token Lifecycle

- **Signing Algorithm**: HMAC-SHA256 (`Keys.hmacShaKeyFor(secret.getBytes())`).
- **Secret Key**: Minimum 256-bit entropy configured via `JWT_SECRET` environment variable with safe local fallback.
- **Claims Included**:
  - `sub`: User identifier / username
  - `role`: Role string (`ADMIN`, `MANAGER`, `CUSTOMER`)
  - `authorities`: Granted authorities array (`ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_CUSTOMER`)
  - `iat`: Timestamp of issuance
  - `exp`: Expiration (default 24 hours)

### Authentication Flow
1. **Login Request**: Client sends `POST /api/auth/login` with credentials or OTP.
2. **Verification**: `auth-service` verifies password hash via BCrypt (or matches active, non-expired OTP).
3. **Token Issuance**: Returns `{ "token": "...", "username": "admin", "role": "ADMIN", ... }`.
4. **Header Attachment**: Frontend Axios interceptor attaches `Authorization: Bearer <token>` to all subsequent API Gateway requests.

---

## 6. Role-Based Access Control (RBAC)

Authorization is strictly enforced on the backend at microservice boundaries (never trusting client-side claims):

- **ADMIN**:
  - Full administrative authority.
  - Delete operations on Products, Categories, Brands, Warehouses.
  - User privilege assignments and audit reconciliations.
  - Approve inter-warehouse stock transfers.
- **MANAGER**:
  - Create and update Products, Categories, and Brands.
  - Create warehouses, add/adjust stock, request and dispatch transfers.
  - Update Order status (`CONFIRMED`, `CANCELLED`).
  - Cannot delete warehouses or assign Admin roles.
- **CUSTOMER**:
  - Browse products, categories, brands, and public warehouse locations.
  - Place orders (`POST /api/orders`) and view own customer order history.
  - Attempting any Admin/Manager mutation results in HTTP 403 Forbidden.

---

## 7. Robust Error Handling Architecture

Every service and API Gateway uses `@ControllerAdvice` to format all application errors into a consistent JSON contract:

```json
{
  "timestamp": "2026-10-30T12:00:00.000Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation Failed",
  "path": "/api/products",
  "code": "VALIDATION_FAILED",
  "fieldErrors": {
    "price": "Selling price must be positive",
    "sku": "SKU cannot be blank"
  }
}
```

### Standard Status Codes Handled:
- `400 Bad Request`: Validation failure (`MethodArgumentNotValidException`), malformed payload, same-warehouse transfer.
- `401 Unauthorized`: Missing `Authorization` header, invalid signature, expired JWT, invalid OTP.
- `403 Forbidden`: Insufficient role authority (e.g. `CUSTOMER` attempting `POST /api/products`).
- `404 Not Found`: Non-existent product ID, unknown warehouse, unknown gateway route.
- `409 Conflict`: Duplicate SKU, duplicate user email, concurrent optimistic locking collision.
- `503 Service Unavailable`: Target microservice instance down, connection refused, circuit tripped.

---

## 8. OpenFeign Service Integration

The Order service integrates with downstream inventory and catalog services via declarative OpenFeign clients:
- **Eureka Discovery**: Feign clients specify `@FeignClient(name = "inventory-service")` without hardcoded URLs.
- **Connection & Read Timeouts**:
  ```properties
  spring.cloud.openfeign.client.config.default.connect-timeout=5000
  spring.cloud.openfeign.client.config.default.read-timeout=5000
  ```
- **Error Propagation**: Custom Feign error decoder / exception handling converts `RetryableException` (downstream down) into controlled HTTP 503 instead of thread exhaustion.

---

## 9. PostgreSQL Databases & Flyway Migrations

The architecture enforces database-per-service isolation with 4 independent PostgreSQL databases:
1. `omnistock_auth` on port `5431`
2. `omnistock_product` on port `5433`
3. `omnistock_inventory` on port `5434`
4. `omnistock_order` on port `5435`

- **Flyway Migrations**: Applied automatically on startup (`spring.flyway.enabled=true`).
- **No In-Memory H2**: Production-grade relational persistence with real foreign keys, constraints, and ACID transactions.
- **Connection Resilience**: HikariCP connection pooling with automatic reconnection and transaction rollback on failure.

---

## 10. Testing Strategy & Execution

Testing consists of comprehensive Mockito/JUnit 5 test suites across all backend modules verifying:
- Route matching and edge authentication filter behavior.
- JWT generation, claims parsing, and tampering rejection.
- RBAC role validation across Admin, Manager, Customer, and unauthenticated callers.
- Business rules: SKU uniqueness, stock reservation limits, inter-warehouse transfers, idempotency.
- Feign failure propagation and controlled 503 responses.

### Test Execution Command:
```bash
cd BACKEND
mvn clean test
```

### Test Results Breakdown:
- **`api-gateway`**: 12 tests passing
- **`auth-service`**: 28 tests passing (1 integration test skipped in offline containerless mode)
- **`product-service`**: 20 tests passing
- **`inventory-service`**: 22 tests passing
- **`order-service`**: 13 tests passing
- **Total Backend Reactor**: **95 Tests Passing, 0 Failures, 0 Errors!**

---

## 11. Positive Test Cases Matrix

| Test Suite | Scenario | Expected Status |
| :--- | :--- | :--- |
| `AuthServiceSecurityAndOtpTest` | Valid user registration & BCrypt hashing | 200 / 201 OK |
| `AuthServiceSecurityAndOtpTest` | Valid OTP submission for verified user | 200 OK |
| `AuthServiceSecurityAndOtpTest` | Admin login returns valid signed JWT token | 200 OK |
| `ProductControllerRbacAndValidationTest` | Admin creates valid product with complete fields | 201 Created |
| `ProductControllerRbacAndValidationTest` | Public access to get products list | 200 OK |
| `StockTransferServiceTest` | Manager initiates stock transfer between 2 warehouses | 200 / 201 OK |
| `StockTransferServiceTest` | Admin approves transfer and stock reservation increases | 200 OK |
| `StockTransferServiceTest` | Source warehouse dispatches and stock decreases | 200 OK |
| `StockTransferServiceTest` | Destination warehouse receives and stock increases | 200 OK |
| `OrderServiceApplicationTests` | Customer places order with valid inventory items | 201 Created |
| `RouteValidatorTest` | Public routes allowed through Gateway without JWT | Allowed |

---

## 12. Negative Test Cases Matrix

| Test Suite | Negative Scenario | Expected Status |
| :--- | :--- | :--- |
| `AuthenticationFilterTest` | Protected route accessed without `Authorization` header | 401 Unauthorized |
| `AuthenticationFilterTest` | Protected route accessed with invalid/tampered JWT | 401 Unauthorized |
| `ProductControllerRbacAndValidationTest` | Customer attempts to create product | 403 Forbidden |
| `ProductControllerRbacAndValidationTest` | Manager attempts to delete product (Admin only) | 403 Forbidden |
| `InventoryControllerRbacTest` | Customer attempts to create warehouse | 403 Forbidden |
| `InventoryControllerRbacTest` | Manager attempts to delete warehouse | 403 Forbidden |
| `CategoryAndBrandServiceTest` | Attempting to create duplicate category name | 400 Bad Request |
| `CategoryAndBrandServiceTest` | Attempting to delete category with active products | 400 Bad Request |
| `ProductControllerRbacAndValidationTest` | Product creation with negative selling price | 400 Bad Request |
| `ProductControllerRbacAndValidationTest` | Product creation with blank name or SKU | 400 Bad Request |
| `StockTransferServiceTest` | Transfer requested where source equals destination | 400 Bad Request |
| `StockTransferServiceTest` | Transfer requested with quantity exceeding stock | 400 / 409 Conflict |
| `GatewayExceptionHandlerTest` | Gateway request to offline downstream microservice | 503 Service Unavailable |
| `GatewayExceptionHandlerTest` | Client requests non-existent route on Gateway | 404 Not Found |

---

## 13. End-to-End Business Demonstration

A full business scenario flow can be demonstrated directly through the API Gateway (Port 8080):

1. **Identity Setup**:
   - `POST /api/auth/register` (Admin & Customer).
   - `POST /api/auth/login` -> obtain JWT tokens for Admin and Customer.
2. **Catalog Creation**:
   - `POST /api/products/categories` -> Create Category "Electronics".
   - `POST /api/products/brands` -> Create Brand "Logitech".
   - `POST /api/products` -> Create Product "Logitech MX Master 3S" (SKU `LOGI-MX3S-001`).
3. **Multi-Warehouse Stock Management**:
   - `POST /api/inventory/warehouses` -> Create Bangalore Central Hub (WH 1).
   - `POST /api/inventory/warehouses` -> Create Hyderabad Distribution Center (WH 2).
   - `POST /api/inventory` -> Add 100 units to WH 1.
4. **Inter-Warehouse Stock Transfer**:
   - `POST /api/inventory/transfers` -> Request transfer of 20 units WH 1 -> WH 2.
   - `PUT /api/inventory/transfers/{id}/approve` -> Approve transfer (reserves 20 units in WH 1).
   - `PUT /api/inventory/transfers/{id}/dispatch` -> Dispatch transfer (WH 1 physical stock becomes 80).
   - `PUT /api/inventory/transfers/{id}/receive` -> Receive transfer (WH 2 physical stock becomes 20).
5. **Customer Purchasing**:
   - `POST /api/orders` (as Customer) -> Order 2 units from WH 2.
   - Stock in WH 2 validates and confirms order.

---

## 14. Failure & Recovery Demonstration

1. **Downstream Service Failure**:
   - Stop `product-service`: `kill <pid>` (or `docker stop omnistock-product`).
   - Call `GET http://localhost:8080/api/products` via API Gateway.
   - Gateway intercepts `ConnectException` and immediately returns:
     ```json
     {
       "timestamp": "...",
       "status": 503,
       "error": "Service Unavailable",
       "message": "Downstream microservice is temporarily unavailable. Please retry shortly.",
       "path": "/api/products",
       "code": "SERVICE_UNAVAILABLE"
     }
     ```
2. **System Recovery**:
   - Start `product-service`.
   - Eureka registers instance within renewal period.
   - Next call to `GET http://localhost:8080/api/products` returns 200 OK with product catalog.

---

## 15. Postman Testing Guide

The complete Postman test suite is provided in:
- `BACKEND/StockFlow_Review2_Postman_Collection.json`
- `BACKEND/OmniStock_Postman_Collection.json`

### 10 Test Folders:
1. `01 Authentication`: Registration, OTP, Login (sets `token`, `adminToken`, `managerToken`, `customerToken`).
2. `02 Products`: Create, Read (all & by SKU), Update, Delete with RBAC.
3. `03 Categories`: Create, Read, Update, Delete.
4. `04 Brands`: Create, Read, Update, Delete.
5. `05 Warehouses`: Source and Destination warehouse setup and inspection.
6. `06 Inventory`: Stock additions, product lookups, low-stock warnings, physical audit reconciliation.
7. `07 Transfers`: Transfer lifecycle (Request -> Approve -> Dispatch -> Receive).
8. `08 Orders`: Order placement, retrieval, and status management.
9. `09 Security`: Tests for missing JWT (401), invalid JWT (401), and customer unauthorized role access (403).
10. `10 Negative Tests`: Negative price validation (400), nonexistent entity (404), invalid transfer (400), invalid gateway route (404), insufficient inventory (400/409).

---

## 16. Commands to Run the System

### Option A: Local Maven Run (Recommended for Dev & Live Testing)
```bash
# 1. Start PostgreSQL databases
cd BACKEND
docker compose up -d postgres-auth postgres-product postgres-inventory postgres-order

# 2. Start Eureka Server (Terminal 1)
cd eureka-server && mvn spring-boot:run

# 3. Start Microservices (Terminals 2, 3, 4, 5)
cd auth-service && mvn spring-boot:run
cd product-service && mvn spring-boot:run
cd inventory-service && mvn spring-boot:run
cd order-service && mvn spring-boot:run

# 4. Start API Gateway (Terminal 6)
cd api-gateway && mvn spring-boot:run

# 5. Start React Frontend (Terminal 7)
cd ../FRONTEND && npm run dev
```

### Option B: All-in-One Docker Compose
```bash
cd BACKEND
docker compose up --build -d
```

---

## 17. System Ports Reference

| Component | Port | Health / Verification URL |
| :--- | :--- | :--- |
| Eureka Server | `8761` | `http://localhost:8761` |
| API Gateway | `8080` | `http://localhost:8080/actuator/health` |
| Auth Service | `8081` | `http://localhost:8081/actuator/health` |
| Product Service | `8082` | `http://localhost:8082/actuator/health` |
| Inventory Service | `8083` | `http://localhost:8083/actuator/health` |
| Order Service | `8084` | `http://localhost:8084/actuator/health` |
| React Frontend | `5173` | `http://localhost:5173` |
| Postgres Auth DB | `5431` | `localhost:5431/omnistock_auth` |
| Postgres Product DB| `5433` | `localhost:5433/omnistock_product` |
| Postgres Inventory DB| `5434` | `localhost:5434/omnistock_inventory` |
| Postgres Order DB | `5435` | `localhost:5435/omnistock_order` |

---

## 18. Expected Verification Results

- All backend microservices compile cleanly with Java 21 / Spring Boot 3.4+.
- Eureka dashboard displays all 5 clients registered and `UP`.
- Spring Boot Actuator `/actuator/health` returns `{"status":"UP"}` across every service.
- All 95 automated unit and controller tests pass with zero failures.
- Postman Collection passes all assertions across folders 01 through 10.
