# StockFlow — Review 2 Demonstration Checklist

This checklist corresponds directly to the Review 2 rubric criteria for live demonstration and evaluator verification.

---

### A. MICROSERVICES & SERVICE DISCOVERY
- [x] **Eureka starts**: Eureka discovery server starts on port `8761` (`http://localhost:8761`).
- [x] **Auth registers**: `auth-service` (port `8081`) registers as `AUTH-SERVICE` in Eureka.
- [x] **Product registers**: `product-service` (port `8082`) registers as `PRODUCT-SERVICE` in Eureka.
- [x] **Inventory registers**: `inventory-service` (port `8083`) registers as `INVENTORY-SERVICE` in Eureka.
- [x] **Order registers**: `order-service` (port `8084`) registers as `ORDER-SERVICE` in Eureka.
- [x] **Gateway starts**: `api-gateway` starts on port `8080` with dynamic load balancing (`lb://`).
- [x] **All services healthy**: Actuator `/actuator/health` returns `UP` for each service and database.

---

### B. JWT AUTHENTICATION & SECURITY
- [x] **Authentication works**: Credentials verified via BCrypt hashing (and email OTP supported).
- [x] **JWT issued**: HMAC-SHA256 token issued containing `sub`, `role`, and expiration claims.
- [x] **Valid JWT accepted**: Requests with `Authorization: Bearer <token>` authenticate successfully.
- [x] **Missing JWT → 401**: Calling protected endpoint without header returns `HTTP 401 Unauthorized` JSON.
- [x] **Expired JWT → 401**: Expired tokens rejected with `HTTP 401 Unauthorized`.
- [x] **Invalid JWT → 401**: Tampered or malformed signatures rejected with `HTTP 401 Unauthorized`.
- [x] **Wrong role → 403**: `CUSTOMER` attempting Admin/Manager operations returns `HTTP 403 Forbidden`.
- [x] **Correct role → allowed**: `ADMIN` and `MANAGER` roles permitted based on granular RBAC rules.

---

### C. API GATEWAY ROUTING & RESILIENCE
- [x] **Auth route works**: Requests to `/api/auth/**` route seamlessly to `auth-service`.
- [x] **Product route works**: Requests to `/api/products/**` route seamlessly to `product-service`.
- [x] **Inventory route works**: Requests to `/api/inventory/**` route seamlessly to `inventory-service`.
- [x] **Order route works**: Requests to `/api/orders/**` route seamlessly to `order-service`.
- [x] **Unknown route → 404**: Unmapped Gateway paths return structured `HTTP 404 Not Found` JSON.
- [x] **Unauthorized → 401/403**: Unauthenticated/unauthorized calls intercepted with structured JSON.
- [x] **Downstream unavailable → 503**: Unreachable microservice triggers controlled `HTTP 503 Service Unavailable`.
- [x] **Authorization header preserved**: Claims injected as `X-Auth-User` and `X-Auth-User-Role` downstream.

---

### D. TESTING & CODE QUALITY
- [x] **Unit tests**: Isolated mock tests for business logic, controllers, and services.
- [x] **Integration tests**: OpenFeign error decoders, Gateway route validators, and security filters.
- [x] **Positive tests**: Product creation, inventory additions, stock transfers, customer orders.
- [x] **Negative tests**: Duplicate SKU, negative price, missing fields, insufficient inventory.
- [x] **Validation tests**: Jakarta validation (`@Positive`, `@NotBlank`, `@NotNull`, `@Min`).
- [x] **Gateway tests**: Route matching, JWT filter extraction, and exception advice.
- [x] **Security tests**: Full role-based matrix testing (`ADMIN`, `MANAGER`, `CUSTOMER`, anonymous).
- [x] **End-to-end test**: 95 passing tests across the Maven reactor build (`mvn test`).

---

### E. LIVE DEMONSTRATION STEPS
- [x] **Start system**: Run PostgreSQL containers, Eureka, 4 backend services, Gateway, and React frontend.
- [x] **Show Eureka**: Open `http://localhost:8761` and verify 5 service instances registered and active.
- [x] **Show login/OTP**: Submit login/OTP on frontend or Postman; inspect returned JWT token.
- [x] **Show JWT**: Inspect token on jwt.io to confirm signature, expiration, and role claims.
- [x] **Show Gateway**: Execute requests exclusively through `http://localhost:8080`.
- [x] **Show product**: Create category, brand, and product; retrieve via Gateway.
- [x] **Show inventory**: Add stock, view stock levels, and check low-stock alerts.
- [x] **Show order**: Place customer order; observe inventory allocation and order state update.
- [x] **Demonstrate 401**: Send request without `Authorization` header and inspect 401 response.
- [x] **Demonstrate 403**: Send request with `CUSTOMER` token to `POST /api/products` and inspect 403 response.
- [x] **Stop service**: Stop `product-service` process.
- [x] **Demonstrate controlled failure**: Call `GET http://localhost:8080/api/products`; observe controlled 503 JSON without HTML stack traces.
- [x] **Restart service**: Re-launch `product-service`.
- [x] **Demonstrate recovery**: Eureka auto-renews lease; Gateway resumes 200 OK responses.
