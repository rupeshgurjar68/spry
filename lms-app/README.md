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

## JWT Authentication Flow

1. Login:
   - `POST /api/auth/login`
   - body:
     ```json
     {
       "username": "admin",
       "password": "admin123"
     }
     ```
2. Copy token from response.
3. Send header for protected APIs:
   - `Authorization: Bearer <token>`

## API Endpoints

### Auth

- `POST /api/auth/login`

### Books

- `POST /api/books` (ADMIN)
- `GET /api/books` (ADMIN, MEMBER)
- `GET /api/books/{id}` (ADMIN, MEMBER)
- `PUT /api/books/{id}` (ADMIN)
- `DELETE /api/books/{id}` (ADMIN, soft delete)
- `GET /api/books/search?query=<term>` (ADMIN, MEMBER)

### Wishlist

- `POST /api/books/{bookId}/wishlist` (ADMIN, MEMBER)

## Sample End-to-End Flow

1. Login as admin and get JWT.
2. Create a book with status `BORROWED`.
3. Add wishlist entry for users with `POST /api/books/{bookId}/wishlist`.
4. Update the same book status to `AVAILABLE`.
5. Confirm async notification logs:
   - `Notification prepared for user_id: ... Book [Title] is now available.`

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
