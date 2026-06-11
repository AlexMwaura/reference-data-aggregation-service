# Troubleshooting Guide

## Common Issues

### 1. Application Fails to Start

**Symptom:** Pod in CrashLoopBackOff or startup probe failure.

**Check logs:**
```bash
kubectl -n rdas logs -l app.kubernetes.io/name=rdas-app --previous
```

**Common causes:**

| Cause | Solution |
|-------|----------|
| MySQL not ready | Ensure MySQL pod is running: `kubectl -n rdas get pods -l app.kubernetes.io/name=rdas-mysql` |
| Wrong DB credentials | Verify secret values: `kubectl -n rdas get secret rdas-secret -o jsonpath='{.data.DB_USERNAME}' \| base64 -d` |
| SOAP provider unreachable | Check network policies; app will start but initial sync will fail (this is non-fatal) |
| Insufficient memory | Increase memory limits in deployment.yml |

### 2. Data Sync Failures

**Symptom:** `GET /api/v1/admin/sync/status` returns `FAILED`.

**Check sync status:**
```bash
curl http://localhost:8080/api/v1/admin/sync/status
```

**Common causes:**

| Cause | Solution |
|-------|----------|
| SOAP provider down | Check circuit breaker state at `/actuator/health`; wait for recovery and trigger manual sync |
| Rate limit exceeded | Should not happen (configured at 90/100 req/min); check if multiple pods are syncing simultaneously |
| Network timeout | Increase `soap.client.read-timeout` in application.yml |

**Manual re-sync:**
```bash
curl -X POST http://localhost:8080/api/v1/admin/sync
```

### 3. Circuit Breaker Open

**Symptom:** Health check shows circuit breaker in OPEN state.

**Check:**
```bash
curl http://localhost:8080/actuator/health | jq '.components.circuitBreakers'
```

**Resolution:**
- The circuit breaker will automatically transition to HALF_OPEN after 60 seconds
- If the SOAP provider is healthy, it will close after 3 successful probe calls
- No manual intervention needed; the system self-heals

### 4. High Memory Usage

**Symptom:** OOMKilled or high memory metrics.

**Check:**
```bash
kubectl -n rdas top pods
```

**Solutions:**
- Increase memory limits in deployment.yml
- Check HikariCP pool size (default 20 connections)
- Verify JVM heap settings (`-XX:MaxRAMPercentage=75.0` in Dockerfile)

### 5. Slow API Responses

**Symptom:** Response times > 100ms.

**Possible causes:**

| Cause | Diagnostic | Solution |
|-------|-----------|----------|
| Cache miss | Check `/actuator/caches` | First request after sync/restart is expected to be slower |
| Database slow | Check `kubectl -n rdas logs` for slow query warnings | Add indexes, check connection pool |
| High load | Check HPA status: `kubectl -n rdas get hpa` | Scale up replicas |

### 6. MySQL Connection Issues

**Symptom:** `Connection refused` or `Too many connections`.

**Check MySQL:**
```bash
kubectl -n rdas exec -it deploy/rdas-mysql -- mysqladmin -u root -p status
```

**Solutions:**
- Verify MySQL pod is running and healthy
- Check PVC is bound: `kubectl -n rdas get pvc`
- For too many connections, reduce HikariCP pool size per pod or increase MySQL `max_connections`

### 7. Pod Scheduling Issues

**Symptom:** Pod stuck in Pending state.

**Check:**
```bash
kubectl -n rdas describe pod <pod-name>
```

**Common causes:**
- Insufficient cluster resources (CPU/memory)
- PVC cannot be bound (storage class not available)
- Node selector/affinity constraints not met

## Useful Commands

```bash
# View all resources in namespace
kubectl -n rdas get all

# Stream application logs
kubectl -n rdas logs -l app.kubernetes.io/name=rdas-app -f

# Enter MySQL shell
kubectl -n rdas exec -it deploy/rdas-mysql -- mysql -u rdas -p rdas_db

# Port-forward for local access
kubectl -n rdas port-forward svc/rdas-app 8080:8080

# Check events
kubectl -n rdas get events --sort-by='.lastTimestamp'

# Restart deployment
kubectl -n rdas rollout restart deployment/rdas-app

# Check resource usage
kubectl -n rdas top pods
```

## Health Endpoints

| Endpoint                  | Purpose                        |
|---------------------------|--------------------------------|
| `/actuator/health`        | Overall health status          |
| `/actuator/health/liveness` | Kubernetes liveness probe    |
| `/actuator/health/readiness`| Kubernetes readiness probe   |
| `/actuator/metrics`       | Application metrics            |
| `/actuator/prometheus`    | Prometheus scrape endpoint     |
| `/actuator/caches`        | Cache statistics               |
| `/api/v1/admin/sync/status` | Data sync status             |
