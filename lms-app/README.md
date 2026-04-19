# Library Management System (Spring Boot, JDK 21)

Production-oriented backend API for library inventory with JWT security, Swagger docs, soft deletes, async wishlist notifications, and automated tests.

## Tech Stack

- Java 21
- Spring Boot 3.3
- Spring Web, Spring Data JPA, Spring Security
- JWT (`jjwt`)
- Swagger/OpenAPI (`springdoc-openapi`)
- H2 (runtime DB for local development)
- Lombok
- JUnit 5, Mockito, MockMvc
- Docker + Docker Compose

## Core Features

- CRUD for books:
  - Create, Read (paginated), Update, Delete (soft delete)
- Optional filters:
  - `author`, `publishedYear`
- Search endpoint:
  - partial matching on title/author
- Validation:
  - no duplicate ISBN
  - published year cannot be in future
- Async notifications:
  - when status changes `BORROWED -> AVAILABLE`, notifications are prepared in background for all wishlist users
- Security:
  - JWT-based authentication
  - role-based access (`ADMIN`, `MEMBER`)
- API Documentation:
  - Swagger UI and OpenAPI spec
- Observability:
  - actuator health/info/metrics endpoints

## Architecture

- Diagram: `docs/architecture.md`
- Patterns and principles:
  - layered architecture
  - service interfaces and implementations
  - centralized exception handling
  - asynchronous decoupling for notification workflow

## Project Structure

- `controller` - REST endpoints
- `service` and `service/impl` - business logic contracts and implementations
- `repository` - JPA repositories
- `model` - entities and enums
- `security`, `config` - JWT and app/security configuration
- `exception` - custom exceptions and global handler
- `dto` - API contracts
- `src/test` - unit/integration tests

## Default Users

Seeded at startup by `DataInitializer`:

- `admin` / `admin123` (role: `ADMIN`)
- `member` / `member123` (role: `MEMBER`)

## Run Locally

### Prerequisites

- JDK 21
- Maven 3.9+

### Start

```bash
mvn spring-boot:run
```

Application URL:

- API base: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/api-docs`
- H2 console: `http://localhost:8080/h2-console`

## Authentication (JWT)

All `/api/books/**` routes require a JWT except none of them are public—use a token for every books call. `/api/auth/login` is public.

1. **Login** — `POST /api/auth/login` (no `Authorization` header).
2. Copy `token` from the JSON response.
3. **Call protected APIs** with header: `Authorization: Bearer <token>`.

### `POST /api/auth/login`

| Item | Value |
|------|--------|
| **Roles** | Public |
| **Body** | `application/json` |

**Request body (`AuthRequest`)**

| Field | Type | Required | Notes |
|-------|------|----------|--------|
| `username` | string | Yes | Seeded users: `admin`, `member` |
| `password` | string | Yes | See [Default Users](#default-users) |

**Example request**

```json
{
  "username": "admin",
  "password": "admin123"
}
```

**Example response** (`200 OK`, `AuthResponse`)

```json
{
  "token": "<jwt>",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600
}
```

**Example (`curl`)**

```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"admin\",\"password\":\"admin123\"}"
```

Invalid credentials return **`401 Unauthorized`** with a structured JSON error body (see [Error responses](#error-responses-common-shapes)).

---

## API reference — Books and wishlist

Base URL: `http://localhost:8080` (or your host/port).

**Role summary (from `SecurityConfig`)**

| Operation | Roles |
|-----------|--------|
| `POST /api/auth/login` | Public |
| `GET /api/books`, `GET /api/books/{id}`, `GET /api/books/search` | `ADMIN`, `MEMBER` |
| `POST /api/books/{bookId}/wishlist` | `ADMIN`, `MEMBER` |
| `POST /api/books`, `PUT /api/books/{id}`, `DELETE /api/books/{id}` | `ADMIN` only |

**Endpoint quick reference**

| Method | Path | Purpose |
|--------|------|---------|
| `POST` | `/api/auth/login` | Obtain JWT |
| `POST` | `/api/books` | Create book |
| `GET` | `/api/books` | List books (filters + pagination) |
| `GET` | `/api/books/{id}` | Get one book |
| `PUT` | `/api/books/{id}` | Update book |
| `DELETE` | `/api/books/{id}` | Soft-delete book |
| `GET` | `/api/books/search` | Search by title/author substring |
| `POST` | `/api/books/{bookId}/wishlist` | Add wishlist entry for a user |

---

### Books — create

**`POST /api/books`**

| Item | Value |
|------|--------|
| **Roles** | `ADMIN` |
| **Body** | `application/json` |

**Request body (`BookRequest`)**

| Field | Type | Required | Validation / notes |
|-------|------|----------|----------------------|
| `title` | string | Yes | Non-blank |
| `author` | string | Yes | Non-blank |
| `isbn` | string | Yes | Pattern: digits, `X`, `x`, `-` only (e.g. `978-0-123456-78-9`) |
| `publishedYear` | integer | Yes | Min `1450`, max `3000`; cannot be in the future (business rule) |
| `availabilityStatus` | string enum | Yes | `AVAILABLE` or `BORROWED` |

**Example request**

```json
{
  "title": "Designing Data-Intensive Applications",
  "author": "Martin Kleppmann",
  "isbn": "978-1449373320",
  "publishedYear": 2017,
  "availabilityStatus": "BORROWED"
}
```

**Example response** (`201 Created`, `BookResponse`)

```json
{
  "id": 1,
  "title": "Designing Data-Intensive Applications",
  "author": "Martin Kleppmann",
  "isbn": "978-1449373320",
  "publishedYear": 2017,
  "availabilityStatus": "BORROWED",
  "createdAt": "2026-04-20T10:15:30",
  "updatedAt": "2026-04-20T10:15:30"
}
```

Duplicate ISBN → **`409 Conflict`**. Validation errors → **`400 Bad Request`** with `violations` map per field.

---

### Books — list (pagination + filters)

**`GET /api/books`**

| Item | Value |
|------|--------|
| **Roles** | `ADMIN`, `MEMBER` |
| **Query** | Optional filters + Spring Data pagination |

**Query parameters**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `author` | string | No | Case-insensitive **substring** match on author |
| `publishedYear` | integer | No | Filter by publication year |
| `page` | integer | No | Page index (0-based), default `0` |
| `size` | integer | No | Page size, default `10` (`@PageableDefault`) |
| `sort` | string | No | e.g. `title,asc` |

**Example**

```http
GET /api/books?author=Kleppmann&publishedYear=2017&page=0&size=10
Authorization: Bearer <token>
```

**Example response** (`200 OK`, `PaginatedResponse<BookResponse>`)

```json
{
  "items": [
    {
      "id": 1,
      "title": "Designing Data-Intensive Applications",
      "author": "Martin Kleppmann",
      "isbn": "978-1449373320",
      "publishedYear": 2017,
      "availabilityStatus": "BORROWED",
      "createdAt": "2026-04-20T10:15:30",
      "updatedAt": "2026-04-20T10:15:30"
    }
  ],
  "pageNumber": 0,
  "pageSize": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true,
  "hasNext": false,
  "hasPrevious": false
}
```

---

### Books — get by id

**`GET /api/books/{id}`**

| Item | Value |
|------|--------|
| **Roles** | `ADMIN`, `MEMBER` |
| **Path** | `id` — book primary key |

**Example response** (`200 OK`): same single-object shape as one element in `items` above.  
Not found (including soft-deleted) → **`404 Not Found`**.

---

### Books — update

**`PUT /api/books/{id}`**

| Item | Value |
|------|--------|
| **Roles** | `ADMIN` |
| **Body** | Same as [create](#books--create) (`BookRequest`) |

**Example request**

```json
{
  "title": "Designing Data-Intensive Applications",
  "author": "Martin Kleppmann",
  "isbn": "978-1449373320",
  "publishedYear": 2017,
  "availabilityStatus": "AVAILABLE"
}
```

**Example response** (`200 OK`): `BookResponse` with updated `availabilityStatus` and `updatedAt`.

When status changes from `BORROWED` to `AVAILABLE`, the app triggers **async wishlist notifications** (see logs). Duplicate ISBN on another book → **`409`**.

---

### Books — soft delete

**`DELETE /api/books/{id}`**

| Item | Value |
|------|--------|
| **Roles** | `ADMIN` |
| **Response** | **`204 No Content`** (empty body) |

---

### Books — search

**`GET /api/books/search`**

| Item | Value |
|------|--------|
| **Roles** | `ADMIN`, `MEMBER` |
| **Query** | `query` (required) + pagination |

**Query parameters**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `query` | string | Yes | Case-insensitive substring on **title** and **author** (SQL `LIKE`); blank query returns **400** |
| `page`, `size`, `sort` | — | No | Standard Spring Data `Pageable` |

**Example**

```http
GET /api/books/search?query=Klepp&page=0&size=10
Authorization: Bearer <token>
```

**Example response** (`200 OK`): Spring **`Page<BookResponse>`** JSON (includes `content` array of `BookResponse`, plus `totalElements`, `totalPages`, `number`, `size`, etc.).

---

### Wishlist — add entry

**`POST /api/books/{bookId}/wishlist`**

| Item | Value |
|------|--------|
| **Roles** | `ADMIN`, `MEMBER` |
| **Body** | `application/json` |

**Request body (`WishlistRequest`)**

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `userId` | long | Yes | `AppUser` id (on a fresh DB, `admin` is often `1` and `member` often `2`; confirm via DB or API if needed) |

**Example request**

```json
{
  "userId": 1
}
```

**Example response** (`202 Accepted`): empty body.

---

## Error responses (common shapes)

Errors use a consistent JSON envelope: `timestamp` (ISO-8601), `status` (HTTP code), `error` (short category), `message` (safe detail), `path`, `correlationId` (matches `X-Correlation-Id` when the filter ran), `code` (machine-readable enum such as `VALIDATION_FAILED`, `DATABASE_INTEGRITY`), and optional `violations` for field validation.

| Status | When | Notes |
|--------|------|--------|
| `400` | Bean validation | Includes `violations` map; `code`: `VALIDATION_FAILED` |
| `400` | Malformed JSON, constraint violations, bad request | `code`: `BAD_REQUEST` |
| `401` | Bad login | Missing/invalid Bearer token on protected routes (`RestAuthenticationEntryPoint`); wrong password (`GlobalExceptionHandler`) — `code`: `UNAUTHORIZED` |
| `403` | Authenticated but not allowed | `code`: `FORBIDDEN` |
| `404` | Missing resource | `code`: `NOT_FOUND` |
| `409` | Business conflict (e.g. duplicate ISBN) or DB unique constraint | `code`: `CONFLICT` or `DATABASE_INTEGRITY` |
| `503` | Transient DB failure | `code`: `DATABASE_TRANSIENT` |
| `500` | Other DB access errors or unexpected failures | `code`: `DATABASE_ACCESS` or `INTERNAL_ERROR` |

Database constraint failures are logged at **ERROR** with full stack traces; clients receive generic messages without driver-specific SQL text.

---

## Actuator (observability)

Exposed: `health`, `info`, `metrics` (see `application.properties`).

- `GET http://localhost:8080/actuator/health`
- `GET http://localhost:8080/actuator/info`
- `GET http://localhost:8080/actuator/metrics`

---

## Sample end-to-end flow (presentation demo)

1. **`POST /api/auth/login`** as `admin` → copy `token`.
2. **`POST /api/books`** with `availabilityStatus: "BORROWED"` → note `id`.
3. **`POST /api/books/{id}/wishlist`** with `{ "userId": <id> }` (use a valid `AppUser` id from your DB / seed data).
4. **`PUT /api/books/{id}`** with same ISBN/title/author/year but `availabilityStatus: "AVAILABLE"`.
5. Check application logs for async notification lines such as:  
   `Notification prepared for user_id: ... Book [Title] is now available.`

## Docker

### Build and run via Docker Compose

```bash
docker compose up --build
```

### Build image manually

```bash
docker build -t library-management-system:latest .
docker run -p 8080:8080 library-management-system:latest
```

## Tests

Run all tests:

```bash
mvn clean test
```

Coverage includes evaluation criteria:

- validation and error handling (`BookServiceImplTest`, `AuthAndBookIntegrationTest`)
- pagination/search/soft delete behavior (`BookEvaluationCriteriaIntegrationTest`)
- async notification trigger behavior (`BookServiceImplTest`)
- security and authentication flow (`AuthAndBookIntegrationTest`)

## Evaluation Criteria Mapping

- Clean API design:
  - RESTful resources, status codes (`201`, `200`, `204`, `400`, `404`, `409`, `401/403`)
- Efficient queries/schema:
  - indexed-style lookups via JPA methods and custom search query
- Error handling/validation:
  - bean validation + centralized exception advice
- Pagination/search:
  - pageable endpoints with filters and partial search
- Audit trail:
  - soft delete via `deletedAt`
- Async processing:
  - `@Async` notification service triggered on return transition

## Notes for Production Hardening

For real production deployment, replace H2 with PostgreSQL/MySQL and externalize secrets via environment variables or secret manager.
