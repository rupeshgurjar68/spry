# OMS Platform — Live demo script

Use this runbook for **end-to-end demos**: happy path, observability, and **positive / negative / edge** API scenarios. Default entry is the **API Gateway** at `http://localhost:8080`.

---

## 1. Environment & tools

| # | Item | URL / usage | Demo note |
|---|------|-------------|-----------|
| 1 | API Gateway | `http://localhost:8080` | All **business** HTTP calls go here |
| 2 | Eureka | `http://localhost:8761` | Show registered instances |
| 3 | Zipkin | `http://localhost:9411` | Traces after requests (if tracing enabled) |
| 4 | Spring Boot Admin | `http://localhost:9091` | Health / metrics (if running) |
| 5 | Aggregated Swagger | `http://localhost:8080/swagger-ui/index.html` | Same APIs as Postman; UI loads OpenAPI from `/swagger/{service}/v3/api-docs` — services must be in Eureka |
| 6 | Postman | Import `postman/OMS-Platform.postman_collection.json` (if present) | Set `baseUrl`, run **Login** to fill `accessToken` |
| 7 | Kafka | `localhost:9092` (typical) | Needed for order confirmation events and notification projection |

**Typical startup order:** ZooKeeper/Kafka (if used) → **oms-discovery-server** → domain services → **oms-api-gateway** → optional **oms-admin-server**.

---

## 2. Suggested demo identities & static test data

| Role | Field | Suggested value | Notes |
|------|--------|-----------------|--------|
| **New app user** | username / password | `demo_ops` / `Demo@2026!` | Use **Register** first so login is predictable |
| **Seed user** | username | `admin` | Loaded from `oms-auth-service/src/main/resources/data.sql` (BCrypt hash); use **Register** for demos if you do not know the plaintext |
| **Customer** | name / email / address | `Acme Corp` / `buyer@demo.com` / `100 Demo St` | Created via API; record returned **`id`** → **C** |
| **Book** | title / author / isbn / copies | `Demo Book` / `Jane Author` / `ISBN-DEMO-001` / `3` | Record **`id`** → **B** |
| **Order line** | itemName / price / quantity | `Widget` / `19.99` / `2` | Use real **`customerId`** |
| **Order date** | `orderDate` | ISO date, e.g. `2026-04-18` | Must satisfy validation |

---

## 3. End-to-end happy path (single narrative)

| Step | Action | Tool | Expected |
|------|--------|------|------------|
| 1 | Open Eureka dashboard | Browser | `api-gateway`, `auth-service`, `customer-service`, … show **UP** |
| 2 | **Register** `demo_ops` | Postman / Swagger | **200**, `ApiResponse` success |
| 3 | **Login** | Postman / Swagger | **200**, read `data.token` → `Authorization: Bearer <token>` |
| 4 | **Create customer** | `POST /api/v1/customers` | **201**, save `data.id` → **C** |
| 5 | **Create book** | `POST /api/v1/books` | **201**, save `data.id` → **B** |
| 6 | **Create order** | `POST /api/v1/orders` with `customerId: C` | **202**; note `data.id` → **O**; status **PENDING** then async **CONFIRMED** |
| 7 | **Wait 1–3 s**, list orders | `GET /api/v1/orders/customer/{C}` | Until order **O** shows **CONFIRMED** |
| 8 | **Get total** | `GET /api/v1/orders/{O}/total-value` | **200**, `data` = confirmed total |
| 9 | **Wishlist** | `POST /api/v1/books/wishlist` with `customerId: C`, `bookId: B` | **201** |
| 10 | **Notifications** | `GET /api/v1/notifications?customerId=C` | **200**; entries may appear after Kafka processes **`oms.order.confirmed`** |
| 11 | **Zipkin** | Browser | Trace spanning gateway → services |
| 12 | **Return book** (optional) | `PATCH /api/v1/books/{B}/return?count=1` | **200**; may emit **`oms.catalog.book-stock-restored`** when stock rules apply |

**Headers for protected steps (after login):**

- `Authorization: Bearer <access_token>`
- `Content-Type: application/json` (for POST/PATCH with body)
- Optional: `X-Correlation-Id: <uuid>` (correlation / tracing narrative)

---

## 4. API scenario matrix (via gateway)

Base path prefix: `http://localhost:8080/api/v1`

### 4.1 Auth

| Scenario | Request | Body / params | Expected HTTP | Problem `code` (errors) |
|----------|---------|---------------|---------------|-------------------------|
| Register new user | `POST /auth/register` | `{"username":"demo_ops","password":"Demo@2026!"}` | 200 | — |
| Duplicate username | `POST /auth/register` | Same username again | 409 | `resource-conflict` |
| Login | `POST /auth/login` | Valid credentials | 200 | — |
| Wrong password | `POST /auth/login` | Bad password | 401 | Spring Security (not global Problem envelope) |
| Malformed JSON | `POST /auth/login` | Invalid JSON body | 400 | `malformed-json` |

### 4.2 Customers (JWT required except where noted)

| Scenario | Request | Expected | Problem `code` |
|----------|---------|----------|----------------|
| Create | `POST /customers` — valid body | 201 | — |
| List | `GET /customers` | 200 | — |
| Get by id | `GET /customers/{id}` | 200 | — |
| No JWT | `GET /customers` without `Authorization` | 401 | — |
| Not found | `GET /customers/999999` | 404 | `resource-not-found` |
| Validation | `POST /customers` — invalid email / blank name | 400 | `validation-failed` (`fieldErrors`) |

### 4.3 Orders (JWT; Kafka for async confirmation & events)

| Scenario | Request | Expected | Problem `code` |
|----------|---------|----------|----------------|
| Create | `POST /orders` — valid `customerId`, `orderDate`, `items[]` | 202 | — |
| Unknown customer | `POST /orders` — `customerId` not in customer-service | 404 | `resource-not-found` |
| List paged | `GET /orders/customer/{id}?page=0&size=10` | 200 | — |
| Patch status | `PATCH /orders/{id}/status` — `{"status":"CONFIRMED"}` etc. | 200 | — |
| Total (confirmed) | `GET /orders/{id}/total-value` when status **CONFIRMED** | 200 | — |
| Total (not confirmed) | `GET /orders/{id}/total-value` while still **PENDING** (or call too early) | 422 | `business-rule` |
| Unknown order | `GET /orders/{id}/total-value` — bad id | 404 | `resource-not-found` |
| Soft delete | `DELETE /orders/{id}` | 204 | — |
| Validation | `POST /orders` — empty items, invalid price | 400 | `validation-failed` |

**Order status enum:** `PENDING`, `CONFIRMED`, `SHIPPED`, `CANCELLED`.

### 4.4 Catalog — books (JWT)

| Scenario | Request | Expected | Problem `code` |
|----------|---------|----------|----------------|
| Create / list | `POST` / `GET /books` | 201 / 200 | — |
| Wishlist | `POST /books/wishlist` — valid `customerId`, `bookId` | 201 | — |
| Wishlist invalid customer | `POST /books/wishlist` — bad `customerId` | 404 (typical) | `resource-not-found` or dependency errors |
| Return / restock | `PATCH /books/{id}/return?count=1` | 200 | — |

### 4.5 Notifications (JWT)

| Scenario | Request | Expected | Problem `code` |
|----------|---------|----------|----------------|
| List for customer | `GET /notifications?customerId={C}` | 200 | — |
| Missing `customerId` | `GET /notifications` | 400 | `bad-request` |

---

## 5. Observability (talking points)

| Tool | What to show | Talking point |
|------|----------------|---------------|
| **Eureka** | Services registered | Service discovery; gateway uses `lb://` |
| **Gateway** `GET /actuator/health` | UP | Edge health |
| **Zipkin** | Trace for one request | Distributed tracing |
| **Boot Admin** | Instances, health | Central operations view |
| **Kafka** | Topics `oms.order.confirmed`, `oms.catalog.book-stock-restored` | Async integration; notification projection |

---

## 6. Success vs error contracts

| Outcome | Response shape |
|---------|------------------|
| **Success (2xx)** | `ApiResponse<T>`: `success`, `data`, `message`, `timestamp` |
| **Error (4xx/5xx)** | RFC 7807 **Problem Details** (`application/problem+json`): `status`, `detail`, extension **`code`** (e.g. `resource-not-found`, `resource-conflict`, `validation-failed`, `business-rule`, `data-integrity`) |

See `README.md` §9 for full detail.

---

## 7. Demo tips

1. Prefer **Register → Login** as **`demo_ops`** so you never depend on unknown **seed `admin`** password.
2. After **POST /orders**, **poll** customer orders until status is **CONFIRMED** before **`/total-value`**, or you will hit **422** `business-rule` — useful as a **negative** example.
3. **Notifications** may lag slightly until the consumer processes Kafka.
4. Update Postman variables: `customerId`, `orderId`, `bookId` from API responses.

---

## 8. Module ports (reference)

| Service | Port |
|---------|------|
| api-gateway | 8080 |
| discovery-server | 8761 |
| auth-service | 8090 |
| customer-service | 8082 |
| order-service | 8083 |
| catalog-service | 8084 |
| notification-service | 8085 |
| admin-server | 9091 |
| zipkin (Compose) | 9411 |
| kafka (Compose) | 9092 |

---

*Aligned with the multi-module OMS platform; see `README.md` for build, Docker, and troubleshooting.*
