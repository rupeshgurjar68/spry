# OMS Platform — Architecture & API Guide

Enterprise **Order Management** and **library/catalog** capabilities delivered as **Java 21** / **Spring Boot 3.3** microservices: identity, customers, orders, catalog (books + wishlist), and notifications, with an **API Gateway**, **Eureka** discovery, **Kafka** events, **Zipkin** tracing, **Spring Boot Admin**, and **JWT** security.

---

## Table of contents

1. [High-level design (HLD)](#1-high-level-design-hld)
2. [Low-level design (LLD)](#2-low-level-design-lld)
3. [Module map & ports](#3-module-map--ports)
4. [Prerequisites](#4-prerequisites)
5. [How to build](#5-how-to-build)
6. [How to run (local)](#6-how-to-run-local)
7. [How to run (Docker Compose)](#7-how-to-run-docker-compose)
8. [Authentication](#8-authentication)
9. [Complete API reference](#9-complete-api-reference)
10. [Operations & observability](#10-operations--observability)
11. [Troubleshooting](#11-troubleshooting)

---

## 1. High-level design (HLD)

### 1.1 System context

External **clients** (browser, Postman, mobile, BFF) talk only to the **API Gateway** (`:8080`) for business HTTP APIs. The gateway routes to internal **domain services** resolved via **Eureka** (`lb://{service-name}`). **Auth** issues **JWTs**; resource services validate tokens using a shared **HMAC secret** (demo — use asymmetric keys and a secret store in production).

**Infrastructure**: **Apache Kafka** carries domain events (order confirmed, book stock restored). **Zipkin** collects distributed traces. **Spring Boot Admin** aggregates health and metrics for registered instances.

### 1.2 Logical architecture


| Layer             | Responsibility                                                                                                           |
| ----------------- | ------------------------------------------------------------------------------------------------------------------------ |
| **Edge**          | API Gateway — routing, load balancing, correlation id (`X-Correlation-Id`), optional `X-Trace-Id`, aggregated Swagger UI |
| **Discovery**     | Eureka — instance registry and heartbeats                                                                                |
| **Identity**      | Auth — user store, login/register, JWT issuance                                                                          |
| **Domain**        | Customer, Order, Catalog (books + wishlist), Notification (projection from events)                                       |
| **Async**         | Kafka — decouple producers and consumers                                                                                 |
| **Observability** | Zipkin, Prometheus scrape endpoints, Boot Admin                                                                          |


### 1.3 Integration view

```mermaid
flowchart LR
  C[Client] --> GW[API Gateway]
  GW --> A[auth-service]
  GW --> CU[customer-service]
  GW --> O[order-service]
  GW --> CA[catalog-service]
  GW --> N[notification-service]
  O -->|Feign + JWT| CU
  CA -->|Feign + JWT| CU
  O -->|Kafka| K[Kafka]
  CA -->|Kafka| K
  K --> N
  GW --> Z[Zipkin]
  S[Services] --> Z
```



### 1.4 Key design choices

- **Database per service** — each microservice uses its own H2 in-memory DB for local runs (replace with PostgreSQL/MySQL in production).
- **Bounded contexts** — `customerId` in orders/wishlist is a **reference**, not a cross-schema foreign key.
- **API consistency** — Successful JSON bodies use `ApiResponse<T>` (`success`, `data`, `message`, `timestamp`); paginated lists use `PagedResponse`. **Errors** use **RFC 7807** `application/problem+json` via Spring `ProblemDetail` (see [§9](#9-complete-api-reference)), not the `ApiResponse` envelope.
- **Soft delete** — orders use Hibernate `@SQLDelete` / `@Where` for audit-friendly deletes.

---

## 2. Low-level design (LLD)

### 2.1 Repository layout (Maven modules)


| Module                 | Artifact role                                                                                      |
| ---------------------- | -------------------------------------------------------------------------------------------------- |
| `oms-common`           | Shared DTOs (`ApiResponse`, `PagedResponse`), domain exceptions, **RFC 7807** global error handling (`ApiGlobalExceptionHandler`), Kafka topic names, event records |
| `oms-starter-security` | Auto-configured JWT servlet filter + stateless security for resource servers                       |
| `oms-discovery-server`     | Eureka server                                                                                      |
| `oms-api-gateway`          | Spring Cloud Gateway, routes, Swagger aggregation, tracing filter                                  |
| `oms-auth-service`         | JPA `AppUser`, Spring Security, `JwtService` (issue tokens)                                        |
| `oms-customer-service`     | JPA `Customer`, REST CRUD                                                                          |
| `oms-order-service`        | JPA `Order` / `OrderItem` (holds `customerId`), Feign → customer, async finalize, Kafka producer   |
| `oms-catalog-service`      | JPA `Book`, `WishlistEntry`, Feign → customer, Kafka producer                                      |
| `oms-notification-service` | JPA `StoredNotification`, Kafka consumers                                                          |
| `oms-admin-server`         | Spring Boot Admin + Eureka client                                                                  |


### 2.2 Package conventions (per service)

- `api` — REST controllers and request/response DTOs  
- `domain` / `entity` — JPA entities  
- `repository` — Spring Data JPA  
- `service` — business logic  
- `config` — OpenAPI, exception handlers, security (where not using starter)  
- `integration` — Feign clients (order, catalog)  
- `messaging` — Kafka publishers/listeners

### 2.3 Core data and flows

**Order lifecycle**

1. `POST /api/v1/orders` validates payload, persists order **PENDING**, returns **202 Accepted** (async finalization scheduled).
2. Background worker computes line totals, sets **CONFIRMED** and `totalValue`, publishes `oms.order.confirmed` to Kafka.
3. `GET .../total-value` succeeds only when status is **CONFIRMED**.

**Catalog / wishlist**

1. `POST .../books/wishlist` stores `customerId` + `bookId` (customer validated via Feign).
2. `PATCH .../books/{id}/return` increases stock; if stock moves from **0 → >0**, `oms.catalog.book-stock-restored` is published.
3. **notification-service** consumes events and persists notifications; `GET /api/v1/notifications?customerId=` reads the projection.

**Security**

- **auth-service**: form login path issues JWT (`role` claim).
- **Other REST services**: `oms-starter-security` validates Bearer JWT on protected paths; `/actuator/`** and Swagger paths are permitted for ops (tighten in production).

### 2.4 LLD — Kafka topics


| Topic                             | Producer        | Consumer             | Payload intent                          |
| --------------------------------- | --------------- | -------------------- | --------------------------------------- |
| `oms.order.confirmed`             | order-service   | notification-service | Order id, customer id, total, time      |
| `oms.catalog.book-stock-restored` | catalog-service | notification-service | Book id, title, wishlisted customer ids |


---

## 3. Module map & ports


| Service              | HTTP port | Notes                           |
| -------------------- | --------- | ------------------------------- |
| api-gateway          | 8080      | Public API & aggregated Swagger |
| discovery-server     | 8761      | Eureka UI/API                   |
| auth-service         | 8090      | JWT                             |
| customer-service     | 8082      |                                 |
| order-service        | 8083      | Needs Kafka for publish         |
| catalog-service      | 8084      | Needs Kafka for publish         |
| notification-service | 8085      | Needs Kafka for consume         |
| admin-server         | 9091      | Boot Admin UI                   |
| zipkin (Compose)     | 9411      | Trace UI                        |
| kafka (Compose)      | 9092      | Brokers                         |
| zookeeper (Compose)  | 2181      | Kafka dependency                |


---

## 4. Prerequisites

Install and verify the following before building or running anything.

### 4.1 Required (all workflows)

| Software | Purpose | Verify |
| -------- | ------- | ------ |
| **JDK 21** (Temurin, Oracle OpenJDK, or equivalent) | Compile and run all Spring Boot 3.3 services | `java -version` → 21.x |
| **Apache Maven 3.9+** | Build the multi-module project | `mvn -version` |
| **`JAVA_HOME`** | Points to the JDK 21 installation | Windows: `echo %JAVA_HOME%`; Unix: `echo $JAVA_HOME` |

Set `JAVA_HOME` to the JDK root (the directory that contains `bin/java`). On Windows, add `%JAVA_HOME%\bin` to `PATH` if `java` is not already on the path.

### 4.2 Required to run the *complete* stack on your machine

| Software | Purpose |
| -------- | ------- |
| **Apache Kafka** (+ **ZooKeeper** for the Confluent-style images used in Compose) | Order/catalog emit events; notification consumes them |
| **Eureka** (`discovery-server`) | Service discovery for the gateway, Feign, and load balancing |

You can supply Kafka/ZooKeeper/Eureka **either** by running Java processes from this repo **or** by using Docker only for infrastructure (see [§6](#6-how-to-run-local)).

### 4.3 Docker workflow (recommended for a one-command full stack)

| Software | Purpose | Verify |
| -------- | ------- | ------ |
| **Docker Engine** (e.g. Docker Desktop on Windows, or Docker CE on Linux) | Build images and run containers | `docker version` |
| **Docker Compose V2** | `docker compose` subcommand (not the legacy `docker-compose` standalone unless you use that explicitly) | `docker compose version` |

The provided `docker-compose.yml` starts ZooKeeper, Kafka, Zipkin, Eureka, Admin, Gateway, and all microservices. You still need JDK + Maven on the **host** to build JARs before `docker compose build` unless you rely on CI-built images.

### 4.4 Optional

| Tool | Purpose |
| ---- | ------- |
| **Git** | Clone and version the repository |
| **curl** or **Postman** | Exercise HTTP APIs |
| **IDE** (IntelliJ IDEA, VS Code with Java extensions) | Run `@SpringBootApplication` main classes with breakpoints |

### 4.5 Environment variables

Used when overriding defaults in `application.yml` or container `environment` blocks:


| Variable                               | Used by                      | Example                              |
| -------------------------------------- | ---------------------------- | ------------------------------------ |
| `KAFKA_BOOTSTRAP_SERVERS`              | order, catalog, notification | `localhost:9092`                     |
| `ZIPKIN_ENDPOINT`                      | All Boot apps with tracing   | `http://localhost:9411/api/v2/spans` |
| `TRACING_SAMPLE_PROBABILITY`           | All                          | `1.0` (dev)                          |
| `EUREKA_SERVER_URL`                    | All Eureka clients (Compose sets this; avoids unreliable `EUREKA_CLIENT_*` map binding) | `http://discovery-server:8761/eureka/` in Docker, `http://localhost:8761/eureka/` locally |


---

## 5. How to build

From the repository root (`oms-app`):

```bash
mvn clean install
```

Skip tests (faster):

```bash
mvn clean install -DskipTests
```

---

## 6. How to run (local)

This path runs Spring Boot apps on the **host** (JVM), while you can still use Docker **only** for Kafka, Zipkin, or other dependencies.

### 6.1 One-time setup

1. Install **JDK 21** and **Maven 3.9+** ([§4](#4-prerequisites)).
2. From the repository root, build everything:

```bash
mvn clean install
```

Use `mvn clean install -DskipTests` if you need a faster build.

### 6.2 Start infrastructure (pick one approach)

**A — Docker Compose for infrastructure only (minimal containers)**

From the repo root, start ZooKeeper, Kafka, and Zipkin in the background. Eureka and the apps run on the host in the next steps.

```bash
docker compose up -d zookeeper kafka zipkin
```

Wait until Kafka accepts connections (first start can take 30–60 seconds). Check container status:

```bash
docker compose ps
```

Tail logs if needed:

```bash
docker compose logs -f kafka
```

**B — Zipkin only via Docker (you run Kafka yourself)**

```bash
docker run -d --name zipkin -p 9411:9411 openzipkin/zipkin:3.4
```

If you use your own Kafka cluster, set `KAFKA_BOOTSTRAP_SERVERS` (and for Spring Kafka, `SPRING_KAFKA_BOOTSTRAP_SERVERS` if you override) to match your brokers.

**C — No Docker**

Install and start ZooKeeper and Kafka manually so that brokers listen on **`localhost:9092`** (the default in `application.yml`). Optionally run Zipkin with the `docker run` command above.

### 6.3 Recommended startup order (Java processes)

1. **discovery-server** — Eureka must be up before other clients register.
2. **Domain services** — `auth-service`, `customer-service`, `order-service`, `catalog-service`, `notification-service`. Order/catalog/notification require Kafka from [§6.2](#62-start-infrastructure-pick-one-approach).
3. **api-gateway** — routes traffic once services appear in Eureka.
4. **admin-server** (optional) — Spring Boot Admin UI after instances register.

### 6.4 Run each service with Maven

From the repository root, in **separate terminals** (or use an IDE to run the main classes):

```bash
cd oms-discovery-server && mvn spring-boot:run
```

```bash
cd oms-auth-service && mvn spring-boot:run
```

```bash
cd oms-customer-service && mvn spring-boot:run
```

```bash
cd oms-order-service && mvn spring-boot:run
```

```bash
cd oms-catalog-service && mvn spring-boot:run
```

```bash
cd oms-notification-service && mvn spring-boot:run
```

```bash
cd oms-api-gateway && mvn spring-boot:run
```

```bash
cd oms-admin-server && mvn spring-boot:run
```

Alternatively, run each `*Application` main class from your IDE with working directory set to the corresponding module.

### 6.5 Smoke checks

| Check | URL / command |
| ----- | --------------- |
| Eureka dashboard | [http://localhost:8761](http://localhost:8761) |
| Gateway (Swagger) | [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) |
| Zipkin | [http://localhost:9411](http://localhost:9411) |
| Health (example) | `curl -s http://localhost:8083/actuator/health` |

### 6.6 Base URLs

- **Through gateway (recommended for APIs):** `http://localhost:8080`
- **Direct to a service:** `http://localhost:{port}` from the table in [§3](#3-module-map--ports)

---

## 7. How to run (Docker Compose)

This runs **everything** inside containers: Zipkin, ZooKeeper, Kafka, Eureka, Spring Boot Admin, API Gateway, and all domain services. You still build fat JARs on the host with Maven because each `Dockerfile` copies the prebuilt artifact from the module `target/` directory.

### 7.1 Prerequisites

- Docker Engine and **Docker Compose V2** ([§4.3](#43-docker-workflow-recommended-for-a-one-command-full-stack)).
- Successful `mvn clean package` (or `install`) from the repo root so each module’s `target/*.jar` exists.

### 7.2 Build application JARs

From the repository root:

```bash
mvn clean package -DskipTests
```

Use `mvn clean install` if you want tests to run during the build.

### 7.3 Build container images

```bash
docker compose build
```

Build a single service image (example):

```bash
docker compose build api-gateway
```

### 7.4 Start the full stack

Foreground (logs in the terminal):

```bash
docker compose up
```

Detached (background):

```bash
docker compose up -d
```

Recreate containers after image or compose changes:

```bash
docker compose up -d --build
```

### 7.5 Useful Docker commands

| Goal | Command |
| ---- | ------- |
| List running services | `docker compose ps` |
| Follow logs (all) | `docker compose logs -f` |
| Follow one service | `docker compose logs -f api-gateway` |
| Stop stack (keep containers) | `docker compose stop` |
| Stop and remove containers | `docker compose down` |
| Remove containers and named volumes (if any) | `docker compose down -v` |

**Follow logs for a specific container** (service name = Compose `services` key):

| Service | Command |
| ------- | ------- |
| Zipkin | `docker compose logs -f zipkin` |
| ZooKeeper | `docker compose logs -f zookeeper` |
| Kafka | `docker compose logs -f kafka` |
| Eureka | `docker compose logs -f discovery-server` |
| Spring Boot Admin | `docker compose logs -f admin-server` |
| API Gateway | `docker compose logs -f api-gateway` |
| Auth | `docker compose logs -f auth-service` |
| Customer | `docker compose logs -f customer-service` |
| Order | `docker compose logs -f order-service` |
| Catalog | `docker compose logs -f catalog-service` |
| Notification | `docker compose logs -f notification-service` |

Logs are the container **stdout/stderr** (Spring Boot console pattern). Use `docker compose logs --tail=200 api-gateway` for a snapshot without following.

### 7.6 After startup

- Gateway: [http://localhost:8080](http://localhost:8080) — Swagger UI at `/swagger-ui/index.html`
- Eureka: [http://localhost:8761](http://localhost:8761)
- Zipkin: [http://localhost:9411](http://localhost:9411)
- Boot Admin: [http://localhost:9091](http://localhost:9091)

Kafka in Compose listens on **`localhost:9092`** from the host for ad-hoc producers/consumers; internal services use the `kafka:9092` bootstrap address set in `docker-compose.yml`.

Adjust `environment` entries in `docker-compose.yml` if your host networking or ports differ.

---

## 8. Authentication

1. **Register** (optional): `POST /api/v1/auth/register` with JSON body `{ "username", "password" }`.
2. **Login**: `POST /api/v1/auth/login` with the same shape.
3. Use the returned token on protected APIs:

```http
Authorization: Bearer <access_token>
```

**Public (no JWT):** auth register/login, Swagger UI, actuator endpoints (as configured).

**Seed user** (auth DB): see `oms-auth-service/src/main/resources/data.sql` (e.g. `admin` — verify password against your deployment; hash is BCrypt in file). You cannot register again with the same username; the API returns **409 Conflict** with Problem `code` **`resource-conflict`** and detail **Username already exists**.

**Feign (order → customer, catalog → customer)** forwards the **incoming** `Authorization` header so customer validation calls succeed when you call the gateway with a user token.

---

## 9. Complete API reference

### 9.0 Success and error payloads

- **Success (2xx)** — Business JSON is wrapped in **`ApiResponse<T>`**: `{ "success": true, "data": T, "message": "...", "timestamp": "..." }`. Paginated lists use **`PagedResponse`** inside `data` where applicable.
- **Errors (4xx/5xx)** — Bodies are **[RFC 7807](https://datatracker.ietf.org/doc/html/rfc7807) Problem Details** (`Content-Type: application/problem+json`): Spring Boot `ProblemDetail` with fields such as `type`, `title`, `status`, `detail`, `instance`, plus extensions **`code`** (stable machine-readable identifier), **`timestamp`**, optional **`traceId`** (when tracing MDC is populated), optional **`correlationId`** (when the **`X-Correlation-Id`** filter ran), and optional **`fieldErrors`** for validation failures. The `type` URI uses the form `urn:spry:oms:problem:{code}` (for example `urn:spry:oms:problem:resource-not-found`).

This is a **contract change** versus an earlier pattern that returned errors inside `ApiResponse` with `success: false`; clients should branch on HTTP status and parse Problem JSON for errors.

### 9.1 Via API Gateway (prefix: `http://localhost:8080`)

#### Auth (`auth-service`)


| Method | Path                    | Auth | Description                                        |
| ------ | ----------------------- | ---- | -------------------------------------------------- |
| POST   | `/api/v1/auth/register` | No   | Register user (`username`, `password`)             |
| POST   | `/api/v1/auth/login`    | No   | Returns `{ token, tokenType: "Bearer" }` in `data` |


#### Customers (`customer-service`)


| Method | Path                     | Auth | Description                                  |
| ------ | ------------------------ | ---- | -------------------------------------------- |
| POST   | `/api/v1/customers`      | Yes  | Create customer (`name`, `email`, `address`) |
| GET    | `/api/v1/customers`      | Yes  | List all                                     |
| GET    | `/api/v1/customers/{id}` | Yes  | Get by id                                    |


#### Orders (`order-service`)


| Method | Path                                   | Auth | Description                                                                                                                                                        |
| ------ | -------------------------------------- | ---- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| POST   | `/api/v1/orders`                       | Yes  | Create order — body: `customerId`, `orderDate`, `items[]` (`itemName`, `price`, `quantity`). Returns **202**; status starts **PENDING**, then async **CONFIRMED**. |
| GET    | `/api/v1/orders/customer/{customerId}` | Yes  | Paginated orders: query `page` (default 0), `size` (default 10). `data` is `PagedResponse`.                                                                        |
| PATCH  | `/api/v1/orders/{orderId}/status`      | Yes  | Body: `{ "status": "PENDING" | "CONFIRMED" | "SHIPPED" | "CANCELLED" }`                                                                                            |
| GET    | `/api/v1/orders/{orderId}/total-value` | Yes  | Confirmed order total (`BigDecimal`); **422** if not confirmed                                                                                                     |
| DELETE | `/api/v1/orders/{orderId}`             | Yes  | Soft delete — **204**                                                                                                                                              |


#### Books & wishlist (`catalog-service`)


| Method | Path                                | Auth | Description                                                |
| ------ | ----------------------------------- | ---- | ---------------------------------------------------------- |
| POST   | `/api/v1/books`                     | Yes  | Create book (`title`, `author`, `isbn`, `availableCopies`) |
| GET    | `/api/v1/books`                     | Yes  | List books                                                 |
| POST   | `/api/v1/books/wishlist`            | Yes  | Body: `customerId`, `bookId`                               |
| PATCH  | `/api/v1/books/{id}/return?count=1` | Yes  | Increase stock; may emit wishlist notification event       |


#### Notifications (`notification-service`)


| Method | Path                                    | Auth | Description                            |
| ------ | --------------------------------------- | ---- | -------------------------------------- |
| GET    | `/api/v1/notifications?customerId={id}` | Yes  | List stored notifications for customer |


---

### 9.2 Direct service base URLs (same paths, different host:port)

Replace gateway host with:


| Service              | Base URL                |
| -------------------- | ----------------------- |
| auth-service         | `http://localhost:8090` |
| customer-service     | `http://localhost:8082` |
| order-service        | `http://localhost:8083` |
| catalog-service      | `http://localhost:8084` |
| notification-service | `http://localhost:8085` |


Example: `POST http://localhost:8090/api/v1/auth/login` — same path as gateway.

---

### 9.3 Swagger / OpenAPI


| Entry                           | URL                                                                                                  |
| ------------------------------- | ---------------------------------------------------------------------------------------------------- |
| **Aggregated (gateway)**        | [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) — groups all services |
| Per-service OpenAPI (direct)    | `http://localhost:{port}/v3/api-docs`                                                                |
| Per-service Swagger UI (direct) | `http://localhost:{port}/swagger-ui.html`                                                            |
| Proxied OpenAPI via gateway     | `http://localhost:8080/swagger/{auth|customer|order|catalog|notification}/v3/api-docs`               |


---

### 9.4 Example: login and call a protected API (curl)

**PowerShell (Windows):**

```powershell
# Login via gateway
curl.exe -s -X POST http://localhost:8080/api/v1/auth/login `
  -H "Content-Type: application/json" `
  -d '{"username":"youruser","password":"yourpass"}'

# Set token from JSON response (data.token), then:
$TOKEN = "<paste_token_here>"
curl.exe -s http://localhost:8080/api/v1/customers -H "Authorization: Bearer $TOKEN"
```

**Bash (Linux/macOS):**

```bash
# Login via gateway
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"youruser","password":"yourpass"}'

# Export token from JSON (data.token), then:
export TOKEN="<paste_token_here>"

curl -s http://localhost:8080/api/v1/customers \
  -H "Authorization: Bearer $TOKEN"
```

---

### 9.4 (legacy cmd.exe) — batch-style line continuation

```bat
curl -s -X POST http://localhost:8080/api/v1/auth/login ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"youruser\",\"password\":\"yourpass\"}"

set TOKEN=eyJhbGciOi...

curl -s http://localhost:8080/api/v1/customers ^
  -H "Authorization: Bearer %TOKEN%"
```

---

### 9.5 Example: create customer and order

```json
POST /api/v1/customers
{
  "name": "Jane Doe",
  "email": "jane@example.com",
  "address": "1 Main St"
}
```

```json
POST /api/v1/orders
{
  "customerId": 1,
  "orderDate": "2026-04-18",
  "items": [
    { "itemName": "Widget", "price": 19.99, "quantity": 2 }
  ]
}
```

---

## 10. Operations & observability


| Concern                   | URL / endpoint                                                    |
| ------------------------- | ----------------------------------------------------------------- |
| Eureka dashboard          | `http://localhost:8761`                                           |
| Spring Boot Admin         | `http://localhost:9091`                                           |
| Zipkin UI                 | `http://localhost:9411`                                           |
| Health (each service)     | `GET /actuator/health`                                            |
| Liveness / readiness      | `GET /actuator/health/liveness`, `GET /actuator/health/readiness` |
| Prometheus scrape         | `GET /actuator/prometheus`                                        |
| Gateway routes (actuator) | `GET /actuator/gateway/routes` (if exposed)                       |


**Tracing & log correlation:** Console logs include **`svc=`** (service name), **`trace=` / `span=`** (Micrometer tracing → Zipkin when configured), and **`corr=`** ( **`X-Correlation-Id`**, generated at the gateway if missing). Send **`X-Correlation-Id`** on API calls to tie one request across services in log dumps. The gateway echoes **`X-Correlation-Id`** and may add **`X-Trace-Id`** on responses. Feign calls (order/catalog → customer) forward the correlation header when present.

---

## 11. Troubleshooting


| Symptom                                  | Check                                                                          |
| ---------------------------------------- | ------------------------------------------------------------------------------ |
| 503 on order/catalog customer validation | Eureka: `customer-service` registered; Feign can resolve `customer-service`    |
| Order never CONFIRMED                    | Kafka running; order-service logs; `KAFKA_BOOTSTRAP_SERVERS`                   |
| No notifications                         | Kafka consumers; notification-service logs; topic names                        |
| 401 on APIs                              | Valid JWT; login via auth-service; `Authorization: Bearer ...`                 |
| Gateway 404 on `/api/...`                | Route path matches; service registered in Eureka                               |
| Swagger UI blank / 404 / app won’t start / **ERR_TOO_MANY_REDIRECTS** | On the **gateway**, open **`/swagger-ui/index.html`** (e.g. `.../swagger-ui/index.html?urls.primaryName=auth-service`). The old **`/swagger-ui.html`** entry with top-level **`/webjars/**`** can make springdoc bounce redirects forever in the browser. Domain services still use **`/swagger-ui.html`** locally. **springdoc-openapi** must match Spring Boot: this repo uses **Boot 3.3.x** → **springdoc 2.6.x** only (2.7+ needs Spring Framework 6.2 / Boot 3.4+). If the UI loads but specs are empty, ensure downstream services are in **Eureka** so `/swagger/{service}/v3/api-docs` can be proxied. |
| Swagger “Failed to fetch” / CORS / “URL scheme must be http or https” on Try it out | Prefer **`http://localhost:8080/swagger-ui/index.html?urls.primaryName=auth-service`**. **OpenAPI `servers`** must point at the **gateway** (`http://localhost:8080`); auth-service sets this via **`oms.open-api.server-url`** / **`OMS_OPEN_API_SERVER_URL`** so the browser does not call internal hostnames like `auth-service:8090`. |
| Eureka errors / Swagger empty in Docker (`TransportException`, “Cannot execute request on any known server”) | Containers must use **`EUREKA_SERVER_URL=http://discovery-server:8761/eureka/`** (wired in `application.yml` via `${EUREKA_SERVER_URL:...}`). **`EUREKA_CLIENT_SERVICEURL_DEFAULTZONE` often does not apply** to `eureka.client.service-url.defaultZone`. Rebuild **`oms-discovery-server`** image after Dockerfile changes (curl healthcheck). Wait until **`discovery-server` is healthy** before other services start (`depends_on: condition: service_healthy`). |
| Zipkin empty                             | `ZIPKIN_ENDPOINT` reachable; tracing deps on classpath; sample probability > 0 |
| Gateway `NoSuchMethodError: HttpHeaders.headerSet()` (often when **Swagger UI** loads each service’s OpenAPI) | The UI is served on the gateway, but **`/swagger/{service}/v3/api-docs`** is proxied and hits `ForwardedHeadersFilter`. Spring Cloud Gateway 4.1.x needs Spring Framework **6.1.15+** — use Spring Boot **≥3.3.6** (this repo’s parent POM), then **`mvn clean install -U`** and restart the gateway (rebuild Docker image if you use Compose). Confirm with `mvn dependency:tree -pl oms-api-gateway` → `spring-web:6.1.15`. Workaround: open Swagger on a service directly, e.g. `http://localhost:8082/swagger-ui.html`, until the gateway is rebuilt. |


---

## Additional diagram

A broader diagram (including datastores and messaging) is in `**architecture-diagram.md**` in this repository.

---

*Document version: aligned with multi-module `oms-platform` (Spring Boot 3.3.6, Java 21).*