# Part 6: Engineering Discussion

## Part 3: Data Processing Challenge

### Challenge: Processing 250+ countries with a 100 requests/minute rate limit

**Strategy: Bulk Pre-Aggregation with Rate-Limited Sync**

The core insight is that reference data (countries, currencies, languages, continents) changes infrequently. Rather than calling the SOAP provider on every user request, RDAS pre-aggregates all data into a local MySQL database through a controlled synchronization process.

**Sync Process:**

1. **Startup hydration**: On application start, `DataSyncScheduler` fires an `ApplicationReadyEvent` listener that triggers a full sync. This ensures the database is populated before serving traffic.

2. **Scheduled refresh**: A cron job (default: 2 AM daily) re-syncs all data to capture any upstream changes.

3. **Rate-limited SOAP calls**: The sync process makes ~4 + N SOAP calls (4 reference lists + N country detail calls, where N ≈ 250). Resilience4j's `RateLimiter` is configured at 90 requests/minute, providing 10% headroom below the 100 req/min limit. At this rate, a full sync completes in approximately 3 minutes.

4. **Concurrency guard**: An `AtomicBoolean` prevents concurrent sync executions. If a manual sync is triggered while one is already running, it returns the current status rather than starting a duplicate.

5. **Progress tracking**: `SyncMetadata` entity records each sync's status (IN_PROGRESS, SUCCESS, FAILED), duration, country count, and error messages for operational visibility.

**Why this works:**
- REST API queries hit only MySQL + Caffeine cache, never SOAP. This means 0 SOAP calls during normal operation.
- Even with 1,000 concurrent API users, SOAP rate limits are unaffected.
- Data freshness is acceptable: reference data like country names, currencies, and languages change extremely rarely.

**Handling partial failures:**
- Individual country sync failures are logged and skipped (the rest continue)
- The SyncMetadata records partial success counts
- Stale data from the previous successful sync remains available

---

## Part 4: Resilience Challenge

### Challenge: How the system handles a 6-hour SOAP provider outage

RDAS is designed so that a SOAP provider outage has **zero impact on API availability**. Here's how:

**1. Data Independence**

Since all data is pre-aggregated in MySQL, REST API requests never depend on the SOAP provider being available. During a 6-hour outage, all country search, filtering, pagination, and reference data endpoints continue working normally against the local database.

**2. Circuit Breaker Protection**

Resilience4j's circuit breaker monitors SOAP call failures:
- After 5 failures in a 10-call window (50% failure rate), the circuit **opens**
- In the open state, calls fail fast without attempting the network call, preventing thread pool exhaustion
- After 60 seconds, it enters **half-open** state and allows 3 probe calls
- If the provider is still down, the circuit re-opens for another 60 seconds
- This cycle continues until the provider recovers

**3. Retry with Exponential Backoff**

Before tripping the circuit breaker, each SOAP call is retried up to 3 times with exponential backoff (2s, 4s). This handles transient network issues without overwhelming the provider.

**4. Graceful Sync Failure**

When the scheduled sync (2 AM) runs during an outage:
- The sync attempts to call the SOAP provider
- Circuit breaker fast-fails the calls
- `DataSyncService` catches the exception, records FAILED status in `SyncMetadata`
- The previous successful sync's data remains in MySQL, fully intact
- Next scheduled sync (following day at 2 AM, or manual trigger) will refresh data once the provider recovers

**5. Operational Visibility**

- `GET /api/v1/admin/sync/status` shows the last sync result, making it easy to detect that a sync failed
- Circuit breaker state is exposed via `/actuator/health` (shows OPEN/CLOSED/HALF_OPEN)
- Prometheus metrics track failure rates for alerting

**6. Recovery**

When the SOAP provider recovers after the 6-hour outage:
- Circuit breaker detects successful probe calls in half-open state
- Circuit transitions to CLOSED
- An operator can trigger `POST /api/v1/admin/sync` for immediate data refresh
- Alternatively, the next scheduled sync at 2 AM will automatically refresh

**Timeline of a 6-hour outage:**

```
00:00 - SOAP provider goes down
00:00 - REST APIs continue serving from local DB (no impact)
00:01 - Circuit breaker opens after initial sync/retry failures
02:00 - Scheduled sync runs, fails fast (circuit open), FAILED recorded
02:00 - REST APIs still serving (previous day's data)
06:00 - SOAP provider recovers
06:01 - Circuit breaker enters half-open, probe calls succeed
06:01 - Circuit closes, operator triggers manual sync
06:04 - Full sync completes, fresh data available
```

**Key takeaway**: Users experience zero downtime. The worst case is slightly stale data (up to ~30 hours old if the outage spans a scheduled sync window), which is perfectly acceptable for reference data.

---

## Part 6: Engineering Discussion Questions

### Question 1: How would you handle versioning of the REST APIs?

I would implement **URI path versioning** (e.g., `/api/v1/countries`, `/api/v2/countries`) for the following reasons:

**Approach:**
- Each version gets its own controller package (`controller.v1`, `controller.v2`)
- DTOs are versioned as needed (shared when unchanged, separate when breaking)
- Service layer remains version-agnostic; versioning is purely a presentation concern
- Deprecated versions return a `Sunset` header with a deprecation date

**Why URI versioning over alternatives:**
- **Header versioning** (`Accept: application/vnd.rdas.v2+json`) is harder to test and debug (can't paste a URL in a browser)
- **Query parameter versioning** (`?version=2`) pollutes the parameter namespace
- **URI versioning** is explicit, cacheable, and easy to route at the load balancer level

**Migration strategy:**
- Maintain N-1 versions (current + one previous)
- Document breaking changes in release notes
- Provide a migration guide for consumers
- Monitor usage of old versions via metrics and set retirement dates

### Question 2: What monitoring and alerting would you set up for production?

**Metrics (via Micrometer + Prometheus):**
- **Application**: Request rate, latency percentiles (p50/p95/p99), error rate by endpoint
- **Data sync**: Duration, success/failure count, countries synced, last sync timestamp
- **Circuit breaker**: State transitions, failure rate, rejected calls
- **Database**: Connection pool utilization (HikariCP), query execution time
- **JVM**: Heap usage, GC pause times, thread count
- **Cache**: Hit rate, eviction count, size

**Alerting (via Prometheus Alertmanager or Grafana):**
- **Critical**: Circuit breaker OPEN for > 5 minutes, sync failed 2+ consecutive times, database connection pool exhausted
- **Warning**: API latency p99 > 500ms, cache hit rate < 50%, JVM heap usage > 85%
- **Info**: Sync completed successfully, circuit breaker state change

**Dashboards (Grafana):**
- System overview: request volume, error rate, latency
- Data sync panel: last sync time, duration trend, failure history
- Infrastructure: CPU, memory, disk, pod count

**Structured logging:**
- JSON-formatted logs with correlation IDs for request tracing
- Log aggregation via ELK stack or Loki
- Sync progress logs for operational debugging

### Question 3: How would you scale this service to handle 10x the current traffic?

**Horizontal scaling (first priority):**
- The service is stateless (cache is per-instance, database is shared), so horizontal scaling is straightforward
- Kubernetes HPA already configured (2-5 replicas based on CPU/memory)
- Increase HPA max to 10-20 replicas and tune target utilization thresholds

**Database optimization:**
- Add read replicas for MySQL; route read traffic to replicas
- Optimize queries: verify indexes on `name`, `continent_code`, `currency_iso_code` are effective
- Consider connection pooling tuning (increase HikariCP pool size proportionally)

**Caching improvements:**
- Replace Caffeine with Redis for shared cache across instances (avoids cold cache on new pods)
- Increase cache TTL if data staleness tolerance allows
- Add cache warming on pod startup

**Sync optimization:**
- Designate a single pod as the sync leader (via leader election) to avoid all replicas syncing simultaneously
- Implement incremental sync (only fetch changed data) if the SOAP provider supports it
- Use batch inserts more aggressively during sync

**API optimization:**
- Add response compression (gzip)
- Implement ETags for cache validation
- Consider GraphQL or field selection to reduce response payload size

**Infrastructure:**
- Deploy across multiple availability zones for resilience
- Use a CDN for flag image URLs
- Consider database sharding only if data volume grows dramatically (unlikely for reference data)

The key insight is that RDAS's pre-aggregation architecture already handles scale well: since REST queries never hit SOAP, adding more API pods linearly increases throughput without any SOAP rate limit concerns.
