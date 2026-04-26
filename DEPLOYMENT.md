# Deployment Guide

This document provides step-by-step instructions for deploying the Auth Service to production.

---

## Pre-Deployment Checklist

- [ ] Review all configuration settings in `application-prod.yml`
- [ ] Generate a strong random JWT_SECRET (256+ bits)
- [ ] Set up MySQL database with proper credentials
- [ ] Configure environment variables
- [ ] Review SSL/TLS certificate setup (if needed)
- [ ] Configure firewall rules
- [ ] Set up monitoring and logging
- [ ] Test backup and recovery procedures
- [ ] Document runbook for operations team

---

## Environment Variables

Create or update your `.env` file with these required variables:

```bash
# JWT Configuration (Generate a strong random value)
JWT_SECRET=your-very-secure-256-bit-random-secret-key
JWT_ACCESS_EXPIRY=900000
JWT_REFRESH_EXPIRY=2592000000

# Database Configuration
DB_URL=jdbc:mysql://mysql-server:3306/auth_service_db
DB_USER=auth_user
DB_PASSWORD=your-secure-database-password

# Application Configuration
SPRING_PROFILES_ACTIVE=prod
SERVER_PORT=8080
ENVIRONMENT=production
```

### Generating JWT_SECRET

```bash
# Using OpenSSL
openssl rand -base64 32

# Using Java
java -jar spring-boot-jwt.jar --java.security.SecureRandom=NativePRNG
```

---

## Option 1: Docker Compose Deployment

### Prerequisites
- Docker 20.10+
- Docker Compose 1.29+

### Steps

1. **Clone the repository**
```bash
git clone <repository-url>
cd spring-boot-jwt
```

2. **Create `.env` file with production values**
```bash
cp .env.example .env
# Edit .env with your production settings
```

3. **Build and start services**
```bash
docker-compose up -d
```

4. **Verify services are running**
```bash
docker-compose ps
```

5. **Check application logs**
```bash
docker-compose logs -f app
```

6. **Test the application**
```bash
curl http://localhost:8080/auth/me
# Should return 401 Unauthorized (as expected without token)
```

### Stopping and Cleanup
```bash
# Stop services
docker-compose down

# Stop and remove volumes (WARNING: deletes data)
docker-compose down -v
```

---

## Option 2: Kubernetes Deployment

### Prerequisites
- Kubernetes cluster (1.20+)
- kubectl configured
- Helm 3 (optional but recommended)

### Create Kubernetes Resources

1. **Create a namespace**
```bash
kubectl create namespace auth-service
```

2. **Create secrets for sensitive data**
```bash
kubectl create secret generic jwt-secrets \
  --from-literal=JWT_SECRET=your-secret-key \
  --from-literal=DB_PASSWORD=your-db-password \
  -n auth-service
```

3. **Create ConfigMap for configuration**
```bash
kubectl create configmap jwt-config \
  --from-literal=JWT_ACCESS_EXPIRY=900000 \
  --from-literal=JWT_REFRESH_EXPIRY=2592000000 \
  -n auth-service
```

4. **Deploy MySQL database** (use managed service in production)
```bash
kubectl apply -f k8s/mysql-deployment.yaml -n auth-service
```

5. **Deploy the application**
```bash
kubectl apply -f k8s/app-deployment.yaml -n auth-service
```

6. **Verify deployment**
```bash
kubectl get pods -n auth-service
kubectl get services -n auth-service
```

---

## Option 3: Traditional Server Deployment

### Prerequisites
- Java 17 or newer
- MySQL 8.0+
- Linux server (Ubuntu 20.04 LTS recommended)

### Steps

1. **Install Java**
```bash
sudo apt-get update
sudo apt-get install openjdk-17-jre-headless
```

2. **Create application user**
```bash
sudo useradd -m -s /usr/sbin/nologin authservice
```

3. **Build the application**
```bash
./mvnw clean package -DskipTests -P prod
```

4. **Deploy JAR file**
```bash
sudo cp target/jwt-auth-service-*.jar /opt/authservice/app.jar
sudo chown authservice:authservice /opt/authservice/app.jar
sudo chmod 755 /opt/authservice/app.jar
```

5. **Create systemd service file**
```bash
sudo tee /etc/systemd/system/authservice.service > /dev/null <<EOF
[Unit]
Description=JWT Auth Service
After=network.target

[Service]
User=authservice
WorkingDirectory=/opt/authservice
EnvironmentFile=/opt/authservice/.env
ExecStart=/usr/bin/java -jar /opt/authservice/app.jar
Restart=always
RestartSec=10
StandardOutput=journal
StandardError=journal

[Install]
WantedBy=multi-user.target
EOF
```

6. **Start the service**
```bash
sudo systemctl daemon-reload
sudo systemctl enable authservice
sudo systemctl start authservice
```

7. **Check service status**
```bash
sudo systemctl status authservice
```

---

## Security Hardening

### 1. SSL/TLS Configuration

Add to `application-prod.yml`:
```yaml
server:
  ssl:
    key-store: /path/to/keystore.jks
    key-store-password: ${KEYSTORE_PASSWORD}
    key-store-type: JKS
    key-alias: tomcat
```

### 2. Database Security

- Use strong passwords (minimum 20 characters)
- Enable SSL for database connections
- Restrict database user permissions (select, insert, update on auth_service_db only)
- Enable database audit logging
- Regular backups with encryption

### 3. API Security

- Enable HTTPS only (redirect HTTP to HTTPS)
- Implement rate limiting
- Use WAF (Web Application Firewall)
- Implement DDoS protection
- Regular security audits

### 4. Monitoring and Alerts

Recommended tools:
- Prometheus for metrics
- Grafana for visualization
- ELK Stack for logging
- New Relic or DataDog for APM

---

## Database Migrations

For fresh deployments:

```bash
# Spring will automatically create tables on startup with ddl-auto: create
# For updates, use a migration tool like Flyway

# Manual SQL (if needed):
# src/main/resources/db/migration/V1_init_schema.sql
```

---

## Health Checks

### Liveness Check
```bash
curl http://localhost:8080/actuator/health/liveness
```

### Readiness Check
```bash
curl http://localhost:8080/actuator/health/readiness
```

---

## Performance Tuning

### JVM Options
```bash
export JAVA_OPTS="-Xmx512m -Xms512m \
  -XX:+UseG1GC \
  -XX:MaxGCPauseMillis=200 \
  -XX:+ParallelRefProcEnabled \
  -Dspring.jpa.properties.hibernate.jdbc.batch_size=20 \
  -Dspring.jpa.properties.hibernate.order_inserts=true"
```

### Database Connection Pooling
Configured in `application-prod.yml`:
```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 20000
```

---

## Disaster Recovery

### Backup Strategy
- Daily automated backups
- Database backups with point-in-time recovery
- Test backup restore procedures monthly

### Failover
- Use database replication (MySQL Master-Slave)
- Load balancer for application instances
- Health check configuration

---

## Troubleshooting

### Application won't start
```bash
# Check logs
docker-compose logs app
journalctl -u authservice -f

# Verify environment variables
echo $JWT_SECRET
echo $DB_URL
```

### Database connection errors
```bash
# Check connectivity
mysql -h $DB_HOST -u $DB_USER -p$DB_PASSWORD -e "SELECT 1"

# Verify connection pool
curl http://localhost:8080/actuator/health | jq .components.db
```

### High latency
- Check database query performance
- Verify connection pool settings
- Monitor JVM memory usage

---

## Rollback Procedure

1. Keep previous versions of the application
2. Switch traffic back to previous version
3. Investigate the issue
4. Apply fixes and re-test
5. Re-deploy

```bash
# Docker Compose rollback
docker-compose down
git checkout previous-version
docker-compose up -d
```

---

## Support and Escalation

- Check logs first
- Monitor system resources (CPU, Memory, Disk)
- Review recent changes
- Contact DevOps team or support

