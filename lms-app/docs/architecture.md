# Architecture Diagram

```mermaid
flowchart TD
    C[Client / Postman / UI]
    SW[Swagger UI]
    AUTH[Auth Controller]
    BOOK[Book Controller]
    WL[Wishlist Controller]
    SEC[JWT Filter + Spring Security]
    BS[Book Service]
    WS[Wishlist Service]
    NS[Async Notification Service]
    BR[(Book Repository)]
    WR[(Wishlist Repository)]
    UR[(AppUser Repository)]
    DB[(H2 / RDBMS)]

    C --> SW
    C --> SEC
    SW --> SEC
    SEC --> AUTH
    SEC --> BOOK
    SEC --> WL

    AUTH --> UR
    BOOK --> BS
    WL --> WS
    BS --> BR
    WS --> WR
    WS --> BR
    BS --> NS
    NS --> WR

    BR --> DB
    WR --> DB
    UR --> DB
```

## Design Principles Applied

- Layered architecture with clear separation: controller, service, repository, model.
- Interface-driven services (`BookService`, `WishlistService`, `AuthService`) for extensibility and testability.
- Single Responsibility per component (security, domain logic, persistence, exception mapping).
- Open/Closed orientation through abstractions and centralized configuration.
- Validation and exception handling centralized for consistent API contracts.
