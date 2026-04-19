```mermaid
flowchart TB
    subgraph Edge
      GW[API Gateway :8080]
      GW --> CORR[X-Correlation-Id]
      GW --> SW[Aggregated Swagger UI]
    end

    subgraph Ops
      ZK[Zipkin :9411]
      ADM[Spring Boot Admin :9091]
    end

    EU[Eureka :8761]

    subgraph Services
      AUTH[auth-service]
      CUST[customer-service]
      ORD[order-service]
      CAT[catalog-service]
      NOTIF[notification-service]
    end

    subgraph Messaging
      K[(Kafka)]
    end

    Client[Clients / Postman] --> GW
    GW --> AUTH
    GW --> CUST
    GW --> ORD
    GW --> CAT
    GW --> NOTIF

    AUTH --- EU
    CUST --- EU
    ORD --- EU
    CAT --- EU
    NOTIF --- EU
    ADM --- EU

    GW -. Micrometer spans .-> ZK
    AUTH -. traces .-> ZK
    CUST -. traces .-> ZK
    ORD -. traces .-> ZK
    CAT -. traces .-> ZK
    NOTIF -. traces .-> ZK

    ADM -. health or metrics .-> AUTH
    ADM -. health or metrics .-> CUST
    ADM -. health or metrics .-> ORD
    ADM -. health or metrics .-> CAT
    ADM -. health or metrics .-> NOTIF

    ORD -->|Feign + JWT propagate| CUST
    CAT -->|Feign + JWT propagate| CUST

    ORD -->|oms.order.confirmed| K
    CAT -->|oms.catalog.book-stock-restored| K
    K --> NOTIF

    CUST --- DB1[(H2 customerdb)]
    ORD --- DB2[(H2 orderdb)]
    CAT --- DB3[(H2 catalogdb)]
    NOTIF --- DB4[(H2 notificationdb)]
    AUTH --- DB5[(H2 authdb)]
```

**Notes**

- Each service owns its datastore (database-per-service). Replace H2 with managed PostgreSQL in production.
- The gateway terminates the public port; internal services register with Eureka for `lb://` routing.
- JWTs are issued by `auth-service` and validated by resource servers via `oms-starter-security`.
- **Zipkin** receives trace spans from all Spring Boot apps (Micrometer Tracing + Brave). Use **Spring Boot Admin** for live health and metrics; scrape **`/actuator/prometheus`** with Prometheus/Grafana in production.
