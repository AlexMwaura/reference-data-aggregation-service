# Part 1: Solution Design - Architecture Document

## 1. System Overview

The Reference Data Aggregation Service (RDAS) is a Spring Boot microservice that aggregates reference data (countries, currencies, languages, continents) from an external SOAP web service into a local MySQL database, providing fast REST API access with search, filtering, pagination, and sorting capabilities.

## 2. Architectural Pattern: Pre-Aggregation with Local Cache

### Why Pre-Aggregation?

The SOAP provider has a **100 requests/minute rate limit**. With ~250 countries and multiple reference lists, an on-demand approach (calling SOAP per user request) would:
- Quickly exceed rate limits under moderate traffic
- Create unacceptable latency (SOAP round-trips per request)
- Make the system fully dependent on SOAP provider availability

Instead, RDAS uses a **pre-aggregation pattern**: all reference data is synced into MySQL at startup and on a daily schedule. REST API queries are served entirely from the local database, achieving:
- Sub-millisecond response times (vs. hundreds of ms for SOAP)
- Zero SOAP calls during normal API operation
- Graceful handling of SOAP provider outages (stale data is still served)

### Data Flow

```
1. Application Startup
   └──> DataSyncScheduler triggers initial sync
        └──> DataSyncService.synchronize()
             ├── Fetch continents    (1 SOAP call)
             ├── Fetch currencies    (1 SOAP call)
             ├── Fetch languages     (1 SOAP call)
             ├── Fetch country codes (1 SOAP call)
             └── For each country:
                 └── Fetch full details (N SOAP calls, rate-limited)

2. Daily Schedule (2 AM)
   └──> Same sync flow, refreshes all data

3. REST API Request
   └──> CountryService
        └──> Caffeine Cache (1-hour TTL)
             └──> MySQL (JPA + Specifications)
             └──> Never calls SOAP
```

## 3. Component Architecture

### Layer Diagram

```
┌─────────────────────────────────────────────────────┐
│                  REST Controllers                    │
│  CountryController, ReferenceDataController,         │
│  SyncController                                      │
├─────────────────────────────────────────────────────┤
│                  Service Layer                       │
│  CountryService          DataSyncService             │
│  (query + cache)         (SOAP sync orchestration)   │
├─────────────────────────────────────────────────────┤
│               Repository Layer                       │
│  CountryRepository (JpaSpecificationExecutor)        │
│  ContinentRepository, CurrencyRepository,            │
│  LanguageRepository, SyncMetadataRepository          │
├─────────────────────────────────────────────────────┤
│            Integration Layer                         │
│  CountryInfoSoapClient                               │
│  (Circuit Breaker + Retry + Rate Limiter)            │
├─────────────────────────────────────────────────────┤
│                 Data Layer                           │
│  MySQL 8.0 (Country, Continent, Currency,            │
│  Language, SyncMetadata, country_language join table) │
└─────────────────────────────────────────────────────┘
```

### Entity Relationships

```
Continent (1) ──────< (N) Country
Currency  (1) ──────< (N) Country
Language  (M) >────< (N) Country  (via country_language join table)
```

## 4. Data Model

| Entity        | Key Fields                                     | Relationships              |
|---------------|------------------------------------------------|----------------------------|
| Country       | isoCode (PK), name, capitalCity, phoneCode, flagUrl | ManyToOne Continent, ManyToOne Currency, ManyToMany Language |
| Continent     | code (PK), name                                | OneToMany Country          |
| Currency      | isoCode (PK), name                             | OneToMany Country          |
| Language      | isoCode (PK), name                             | ManyToMany Country         |
| SyncMetadata  | id (PK), status, lastSyncTime, countriesSynced, durationMs, errorMessage | None |

## 5. Resilience Strategy

### Circuit Breaker (Resilience4j)
- **Window**: Count-based, 10 calls
- **Threshold**: Opens at 50% failure rate
- **Recovery**: Waits 60s then enters half-open (3 calls)
- **Purpose**: Prevents cascading failures when SOAP provider is down

### Retry
- **Max attempts**: 3
- **Backoff**: Exponential (2s base, 2x multiplier)
- **Triggers**: SocketTimeoutException, WebServiceException

### Rate Limiter
- **Limit**: 90 requests/minute (10% headroom below the 100 limit)
- **Refresh period**: 60 seconds
- **Purpose**: Ensures bulk sync never exceeds SOAP provider limits

## 6. Caching Strategy

- **Technology**: Caffeine in-process cache
- **TTL**: 1 hour
- **Eviction**: All caches evicted after each data sync
- **Cached data**: Country search results, reference data lists
- **Rationale**: Since data changes only once daily (via sync), a 1-hour cache provides excellent hit rates with minimal staleness risk

## 7. Search and Filtering

Dynamic filtering uses the **JPA Specification pattern**, which composes query predicates at runtime:

- **Name**: Case-insensitive `LIKE %value%`
- **Continent**: Exact match on continent code via join
- **Currency**: Exact match on currency ISO code via join
- **Language**: Exact match on language ISO code via ManyToMany join

Multiple filters are combined with AND logic. All queries support:
- **Pagination**: `page` and `size` parameters
- **Sorting**: Any field, ascending or descending (default: `name,asc`)

## 8. Deployment Architecture

```
Kubernetes Cluster
└── Namespace: rdas
    ├── Deployment: rdas-app (2 replicas, HPA 2-5)
    │   ├── Startup Probe (30s initial, 120s max)
    │   ├── Readiness Probe (60s initial)
    │   └── Liveness Probe (90s initial)
    ├── Deployment: rdas-mysql (1 replica, PVC 5Gi)
    ├── Service: rdas-app (ClusterIP:8080)
    ├── Service: rdas-mysql (ClusterIP:3306)
    ├── HPA: cpu 70%, memory 80%
    ├── Ingress: rdas.local
    ├── ConfigMap: rdas-config
    └── Secret: rdas-secret
```

## 9. Monitoring

- **Health**: `/actuator/health` with liveness/readiness probes
- **Metrics**: Micrometer + Prometheus endpoint (`/actuator/prometheus`)
- **Circuit breaker health**: Registered as health indicator
- **Sync status**: `/api/v1/admin/sync/status` endpoint
- **Structured logging**: Correlation IDs, sync progress logging

## 10. Technology Choices Justification

| Decision                  | Rationale                                                    |
|---------------------------|--------------------------------------------------------------|
| Pre-aggregation over on-demand | Eliminates SOAP dependency for reads; respects rate limits |
| Caffeine over Redis       | No network hop; sufficient for single-instance reference data |
| JPA Specifications        | Composable filters without N query methods or raw SQL        |
| Resilience4j over Hystrix | Active maintenance, Spring Boot 3 native support             |
| MySQL over H2 (prod)      | ACID compliance, production-grade persistence                |
| Kubernetes over bare Docker| Horizontal scaling, health management, rolling deploys       |
