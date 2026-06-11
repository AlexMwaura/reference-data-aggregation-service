# Reference Data Aggregation Service (RDAS)

Built for the LOOP DFS Backend Engineer Assessment.

RDAS is a Spring Boot microservice that pre-aggregates country, currency, language, and continent reference data from an external SOAP provider into a local MySQL database, then exposes fast, searchable REST APIs with filtering, pagination, and sorting.

## Architecture Overview

```
                                  +-------------------+
                                  |   SOAP Provider   |
                                  | (CountryInfoSvc)  |
                                  +---------+---------+
                                            |
                                  Scheduled Sync (2 AM daily)
                                  + Startup Hydration
                                  + Rate Limited (90 req/min)
                                            |
+----------+    REST API     +--------------v-----------+      +----------+
|  Client  | <------------> |         RDAS App          |<---->|  MySQL   |
+----------+                |                           |      |   DB     |
                            |  - Country Search API     |      +----------+
                            |  - Reference Data API     |
                            |  - Admin Sync API         |
                            |  - Caffeine Cache         |
                            |  - Circuit Breaker        |
                            |  - Retry + Rate Limiter   |
                            +---------------------------+
```

## Key Design Decisions

- **Pre-aggregation over on-demand**: All SOAP data is synced into MySQL at startup and on schedule, so REST queries never hit the SOAP provider. This keeps well within the 100 req/min rate limit.
- **JPA Specification pattern**: Dynamic multi-field filtering (name, continent, currency, language) without query explosion.
- **Resilience4j**: Circuit breaker, retry with exponential backoff, and rate limiter protect against SOAP provider instability.
- **Caffeine cache**: 1-hour TTL in-memory cache for frequently accessed data, evicted on sync.

## Tech Stack

| Component       | Technology                         |
|-----------------|------------------------------------|
| Framework       | Spring Boot 3.4.1                  |
| Language        | Java 17                            |
| Database        | MySQL 8.0                          |
| Caching         | Caffeine                           |
| SOAP Client     | JAX-WS (jaxws-maven-plugin)        |
| Resilience      | Resilience4j (CB + Retry + RL)     |
| Build           | Maven                              |
| Containerization| Docker (multi-stage)               |
| Orchestration   | Kubernetes                         |
| Monitoring      | Actuator + Micrometer + Prometheus  |

## Prerequisites

- Java 17+
- Maven 3.8+
- Docker & Docker Compose
- MySQL 8.0 (or use Docker Compose)

## Quick Start

### Option 1: Docker Compose (Recommended)

```bash
docker compose up --build
```

The application starts on `http://localhost:8080`. MySQL runs on port `3306`.

### Option 2: Local Development

1. Start MySQL:
```bash
docker run -d --name rdas-mysql \
  -e MYSQL_ROOT_PASSWORD=rootpassword \
  -e MYSQL_DATABASE=rdas_db \
  -e MYSQL_USER=rdas \
  -e MYSQL_PASSWORD=rdas_secret \
  -p 3306:3306 mysql:8.0
```

2. Build and run:
```bash
mvn clean package
java -jar target/rdas-1.0.0.jar
```

## API Endpoints

### Country API
| Method | Endpoint                          | Description                          |
|--------|-----------------------------------|--------------------------------------|
| GET    | `/api/v1/countries`               | Search countries (filter, page, sort)|
| GET    | `/api/v1/countries/{isoCode}`     | Get country by ISO code              |
| GET    | `/api/v1/countries/currency/{code}`| Get countries by currency code       |

### Reference Data API
| Method | Endpoint               | Description            |
|--------|------------------------|------------------------|
| GET    | `/api/v1/continents`   | List all continents    |
| GET    | `/api/v1/currencies`   | List all currencies    |
| GET    | `/api/v1/languages`    | List all languages     |

### Admin API
| Method | Endpoint                   | Description              |
|--------|----------------------------|--------------------------|
| POST   | `/api/v1/admin/sync`       | Trigger manual data sync |
| GET    | `/api/v1/admin/sync/status`| Get last sync status     |

### Query Parameters for `/api/v1/countries`

| Parameter   | Type   | Description                              |
|-------------|--------|------------------------------------------|
| `name`      | String | Partial country name (case-insensitive)  |
| `continent` | String | Continent code (e.g., "AF", "EU")        |
| `currency`  | String | Currency ISO code (e.g., "KES", "USD")   |
| `language`  | String | Language ISO code (e.g., "swa", "eng")   |
| `page`      | int    | Page number (default: 0)                 |
| `size`      | int    | Page size (default: 20)                  |
| `sort`      | String | Sort field,direction (default: name,asc) |

## Testing

```bash
# Run all tests
mvn test

# Run with verbose output
mvn test -X
```

## Health Check

```bash
curl http://localhost:8080/actuator/health
```

## Project Structure

```
src/main/java/com/loopdfs/rdas/
  controller/         - REST controllers
  dto/                - Response DTOs
  entity/             - JPA entities (Country, Continent, Currency, Language, SyncMetadata)
  exception/          - Global exception handling
  integration/        - SOAP client with resilience patterns
  mapper/             - Entity-to-DTO mapping
  repository/         - Spring Data JPA repositories
  scheduler/          - Data sync scheduler
  service/            - Business logic layer
  specification/      - JPA Specification for dynamic filtering
  config/             - Cache and application configuration
```

## Documentation

- [Architecture](ARCHITECTURE.md) - Solution design and system architecture
- [API Documentation](API_DOCUMENTATION.md) - Detailed API reference
- [Deployment](DEPLOYMENT.md) - Kubernetes deployment guide
- [Troubleshooting](TROUBLESHOOTING.md) - Common issues and solutions
- [Engineering Discussion](ENGINEERING_DISCUSSION.md) - Assessment discussion responses
