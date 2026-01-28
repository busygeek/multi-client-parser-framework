# 🚀 Deployment Guide

Complete guide for deploying the Multi-Client Parser Framework to various environments.

## Table of Contents
1. [Local Development](#local-development)
2. [Docker Deployment](#docker-deployment)
3. [Kubernetes Deployment](#kubernetes-deployment)
4. [AWS Deployment](#aws-deployment)
5. [Production Checklist](#production-checklist)

---

## Local Development

### Prerequisites
- Java 11 or 17
- Maven 3.6+
- 4GB RAM minimum

### Build and Run
```bash
# Clone repository
git clone <repository-url>
cd multi-client-parser-framework

# Build
mvn clean install

# Run
mvn spring-boot:run

# Or run JAR directly
java -jar target/multi-client-parser-framework-1.0.0.jar
```

### Development with Hot Reload
```bash
mvn spring-boot:run -Dspring-boot.run.jvmArguments="-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005"
```

---

## Docker Deployment

### Build Docker Image

```bash
# Build image
docker build -t parser-framework:1.0.0 .

# Tag for registry (if needed)
docker tag parser-framework:1.0.0 your-registry/parser-framework:1.0.0
```

### Run with Docker

```bash
# Simple run
docker run -p 8080:8080 parser-framework:1.0.0

# With volume mounts for configs
docker run -p 8080:8080 \
  -v $(pwd)/src/main/resources/client-configs:/app/config/client-configs:ro \
  -v $(pwd)/src/main/resources/templates:/app/config/templates:ro \
  parser-framework:1.0.0

# With environment variables
docker run -p 8080:8080 \
  -e JAVA_OPTS="-Xmx2g" \
  -e SPRING_PROFILES_ACTIVE=production \
  parser-framework:1.0.0
```

### Docker Compose

```bash
# Start services
docker-compose up -d

# View logs
docker-compose logs -f

# Stop services
docker-compose down

# Rebuild and restart
docker-compose up -d --build
```

---

## Kubernetes Deployment

### Prerequisites
- Kubernetes cluster (1.19+)
- kubectl configured
- Docker registry access

### Create Kubernetes Resources

#### 1. ConfigMap for client configs

```yaml
# k8s-configmap.yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: parser-client-configs
  namespace: default
data:
  clientA.yml: |
    client:
      id: clientA
      name: "Client A"
    # ... rest of config
```

#### 2. Deployment

```yaml
# k8s-deployment.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: parser-framework
  namespace: default
spec:
  replicas: 3
  selector:
    matchLabels:
      app: parser-framework
  template:
    metadata:
      labels:
        app: parser-framework
    spec:
      containers:
      - name: parser
        image: parser-framework:1.0.0
        ports:
        - containerPort: 8080
        env:
        - name: JAVA_OPTS
          value: "-Xmx2g -Xms512m"
        - name: SPRING_PROFILES_ACTIVE
          value: "production"
        volumeMounts:
        - name: client-configs
          mountPath: /app/config/client-configs
          readOnly: true
        livenessProbe:
          httpGet:
            path: /api/parse/health
            port: 8080
          initialDelaySeconds: 45
          periodSeconds: 30
        readinessProbe:
          httpGet:
            path: /api/parse/health
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 10
        resources:
          requests:
            memory: "1Gi"
            cpu: "500m"
          limits:
            memory: "2Gi"
            cpu: "1000m"
      volumes:
      - name: client-configs
        configMap:
          name: parser-client-configs
```

#### 3. Service

```yaml
# k8s-service.yaml
apiVersion: v1
kind: Service
metadata:
  name: parser-framework-service
  namespace: default
spec:
  type: LoadBalancer
  ports:
  - port: 80
    targetPort: 8080
    protocol: TCP
  selector:
    app: parser-framework
```

#### 4. Ingress (Optional)

```yaml
# k8s-ingress.yaml
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: parser-framework-ingress
  annotations:
    kubernetes.io/ingress.class: nginx
    cert-manager.io/cluster-issuer: letsencrypt-prod
spec:
  tls:
  - hosts:
    - parser.yourdomain.com
    secretName: parser-tls
  rules:
  - host: parser.yourdomain.com
    http:
      paths:
      - path: /
        pathType: Prefix
        backend:
          service:
            name: parser-framework-service
            port:
              number: 80
```

### Deploy to Kubernetes

```bash
# Create namespace (optional)
kubectl create namespace parser-framework

# Apply configurations
kubectl apply -f k8s-configmap.yaml
kubectl apply -f k8s-deployment.yaml
kubectl apply -f k8s-service.yaml
kubectl apply -f k8s-ingress.yaml

# Check status
kubectl get pods -n default
kubectl get services -n default

# View logs
kubectl logs -f deployment/parser-framework

# Scale deployment
kubectl scale deployment parser-framework --replicas=5
```

---

## AWS Deployment

### Option 1: ECS (Elastic Container Service)

#### Prerequisites
- AWS CLI configured
- ECR repository created
- ECS cluster created

#### Steps

1. **Push image to ECR**
```bash
# Login to ECR
aws ecr get-login-password --region us-east-1 | docker login --username AWS --password-stdin <account-id>.dkr.ecr.us-east-1.amazonaws.com

# Tag image
docker tag parser-framework:1.0.0 <account-id>.dkr.ecr.us-east-1.amazonaws.com/parser-framework:1.0.0

# Push
docker push <account-id>.dkr.ecr.us-east-1.amazonaws.com/parser-framework:1.0.0
```

2. **Create ECS Task Definition**
```json
{
  "family": "parser-framework",
  "containerDefinitions": [
    {
      "name": "parser",
      "image": "<account-id>.dkr.ecr.us-east-1.amazonaws.com/parser-framework:1.0.0",
      "memory": 2048,
      "cpu": 1024,
      "essential": true,
      "portMappings": [
        {
          "containerPort": 8080,
          "protocol": "tcp"
        }
      ],
      "environment": [
        {
          "name": "SPRING_PROFILES_ACTIVE",
          "value": "production"
        }
      ],
      "logConfiguration": {
        "logDriver": "awslogs",
        "options": {
          "awslogs-group": "/ecs/parser-framework",
          "awslogs-region": "us-east-1",
          "awslogs-stream-prefix": "ecs"
        }
      }
    }
  ]
}
```

3. **Create ECS Service**
```bash
aws ecs create-service \
  --cluster parser-cluster \
  --service-name parser-service \
  --task-definition parser-framework \
  --desired-count 3 \
  --launch-type FARGATE \
  --network-configuration "awsvpcConfiguration={subnets=[subnet-xxx],securityGroups=[sg-xxx],assignPublicIp=ENABLED}"
```

### Option 2: Elastic Beanstalk

```bash
# Initialize EB
eb init -p docker parser-framework

# Create environment
eb create parser-prod --instance-type t3.medium

# Deploy
eb deploy

# Check status
eb status

# View logs
eb logs
```

### Option 3: EC2 with Docker

```bash
# SSH to EC2
ssh -i key.pem ec2-user@<instance-ip>

# Install Docker
sudo yum update -y
sudo yum install -y docker
sudo service docker start
sudo usermod -a -G docker ec2-user

# Pull and run image
docker pull <account-id>.dkr.ecr.us-east-1.amazonaws.com/parser-framework:1.0.0
docker run -d -p 80:8080 --restart always \
  --name parser-framework \
  <account-id>.dkr.ecr.us-east-1.amazonaws.com/parser-framework:1.0.0
```

---

## Production Checklist

### Before Deployment

- [ ] Update `application.yml` for production
- [ ] Set appropriate log levels (INFO or WARN)
- [ ] Configure external configuration source
- [ ] Set up proper file size limits
- [ ] Enable HTTP compression
- [ ] Configure caching appropriately
- [ ] Review security settings
- [ ] Set up health check endpoints
- [ ] Configure monitoring and alerts
- [ ] Set up backup for configurations
- [ ] Document all client configurations
- [ ] Test with production-like data volumes
- [ ] Perform load testing
- [ ] Set up SSL/TLS certificates
- [ ] Configure CORS if needed
- [ ] Review and set resource limits

### application-production.yml

```yaml
spring:
  profiles:
    active: production
  
  servlet:
    multipart:
      max-file-size: 200MB
      max-request-size: 200MB

server:
  port: 8080
  compression:
    enabled: true
  
logging:
  level:
    com.framework.parser: INFO
    org.springframework: WARN
  file:
    name: /var/log/parser-framework/application.log
    max-size: 100MB
    max-history: 30

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: when-authorized
```

### Monitoring

#### Prometheus Metrics

Add to `pom.xml`:
```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

Enable in `application.yml`:
```yaml
management:
  endpoints:
    web:
      exposure:
        include: prometheus,health,info,metrics
  metrics:
    export:
      prometheus:
        enabled: true
```

#### CloudWatch (AWS)

Add to `pom.xml`:
```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-cloudwatch2</artifactId>
</dependency>
```

### Backup and Recovery

```bash
# Backup client configurations
tar -czf client-configs-backup-$(date +%Y%m%d).tar.gz \
  src/main/resources/client-configs/

# Backup templates
tar -czf templates-backup-$(date +%Y%m%d).tar.gz \
  src/main/resources/templates/
```

### Performance Tuning

#### JVM Options

```bash
# For production
JAVA_OPTS="-Xms1g -Xmx4g \
  -XX:+UseG1GC \
  -XX:MaxGCPauseMillis=200 \
  -XX:+PrintGCDetails \
  -XX:+PrintGCDateStamps \
  -Xloggc:/var/log/gc.log \
  -Dspring.profiles.active=production"
```

#### Application Properties

```yaml
# Connection pooling
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5

# Cache configuration
spring.cache:
  caffeine:
    spec: maximumSize=1000,expireAfterWrite=2h
```

---

## Troubleshooting

### Common Issues

1. **Out of Memory**
   - Increase JVM heap: `-Xmx4g`
   - Enable streaming mode in configs
   - Reduce file size limits

2. **Slow Performance**
   - Check if streaming is enabled
   - Review logging level (DEBUG = slow)
   - Check database connection pool
   - Monitor GC activity

3. **Config Not Loading**
   - Verify file paths
   - Check YAML syntax
   - Review logs for errors
   - Ensure proper permissions

4. **Container Won't Start**
   - Check logs: `docker logs <container-id>`
   - Verify port availability
   - Check resource limits
   - Validate configuration files

---

## Support

For deployment issues:
1. Check application logs
2. Review health endpoint: `/api/parse/health`
3. Enable debug logging temporarily
4. Check resource utilization

---

**Ready for Production! 🚀**
