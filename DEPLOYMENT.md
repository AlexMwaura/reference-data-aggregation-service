# Kubernetes Deployment Guide

## Prerequisites

- Kubernetes cluster (1.25+)
- kubectl configured
- Docker registry access (for pushing the application image)

## Deployment Steps

### 1. Build and Push Docker Image

```bash
# Build the image
docker build -t rdas:1.0.0 .

# Tag for your registry
docker tag rdas:1.0.0 <your-registry>/rdas:1.0.0

# Push to registry
docker push <your-registry>/rdas:1.0.0
```

### 2. Create Namespace

```bash
kubectl apply -f k8s/namespace.yml
```

### 3. Deploy Configuration and Secrets

```bash
# Create ConfigMap
kubectl apply -f k8s/configmap.yml

# Create Secrets (update values for production!)
kubectl apply -f k8s/secret.yml
```

**Important:** For production, update the base64-encoded secrets in `k8s/secret.yml`:

```bash
# Generate base64 values
echo -n 'your_db_username' | base64
echo -n 'your_db_password' | base64
echo -n 'your_root_password' | base64
```

### 4. Deploy MySQL

```bash
kubectl apply -f k8s/mysql-deployment.yml
```

Wait for MySQL to be ready:

```bash
kubectl -n rdas wait --for=condition=ready pod -l app.kubernetes.io/name=rdas-mysql --timeout=120s
```

### 5. Deploy Application

Update the image in `k8s/deployment.yml` to point to your registry:

```yaml
image: <your-registry>/rdas:1.0.0
```

Then apply:

```bash
kubectl apply -f k8s/deployment.yml
kubectl apply -f k8s/service.yml
```

### 6. Configure Autoscaling

```bash
kubectl apply -f k8s/hpa.yml
```

### 7. Configure Ingress (Optional)

```bash
kubectl apply -f k8s/ingress.yml
```

Update `/etc/hosts` for local testing:

```
<INGRESS_IP>  rdas.local
```

## Quick Deploy (All at Once)

```bash
kubectl apply -f k8s/
```

## Verify Deployment

```bash
# Check all resources
kubectl -n rdas get all

# Check pod status
kubectl -n rdas get pods

# Check logs
kubectl -n rdas logs -l app.kubernetes.io/name=rdas-app -f

# Check health
kubectl -n rdas port-forward svc/rdas-app 8080:8080
curl http://localhost:8080/actuator/health
```

## Configuration

### Environment Variables (ConfigMap)

| Variable                | Default      | Description              |
|-------------------------|--------------|--------------------------|
| SPRING_PROFILES_ACTIVE  | prod         | Spring profile           |
| DB_HOST                 | rdas-mysql   | MySQL hostname           |
| DB_PORT                 | 3306         | MySQL port               |
| DB_NAME                 | rdas_db      | Database name            |

### Secrets

| Key                  | Description           |
|----------------------|-----------------------|
| DB_USERNAME          | Database username     |
| DB_PASSWORD          | Database password     |
| MYSQL_ROOT_PASSWORD  | MySQL root password   |

## Scaling

```bash
# Manual scaling
kubectl -n rdas scale deployment rdas-app --replicas=3

# Check HPA status
kubectl -n rdas get hpa

# View scaling events
kubectl -n rdas describe hpa rdas-app-hpa
```

## Rolling Updates

```bash
# Update image
kubectl -n rdas set image deployment/rdas-app rdas=<your-registry>/rdas:1.1.0

# Check rollout status
kubectl -n rdas rollout status deployment/rdas-app

# Rollback if needed
kubectl -n rdas rollout undo deployment/rdas-app
```

## Resource Limits

| Component | CPU Request | CPU Limit | Memory Request | Memory Limit |
|-----------|-------------|-----------|----------------|--------------|
| RDAS App  | 250m        | 1000m     | 512Mi          | 1Gi          |
| MySQL     | 250m        | 500m      | 512Mi          | 1Gi          |
