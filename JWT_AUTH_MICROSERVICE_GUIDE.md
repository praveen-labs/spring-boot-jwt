# JWT Authentication Microservice - Complete Usage Guide

## 📋 Table of Contents
1. [Project Overview](#project-overview)
2. [Architecture](#architecture)
3. [API Endpoints](#api-endpoints)
4. [Setup & Deployment](#setup--deployment)
5. [Integration Guide](#integration-guide)
6. [Usage Examples](#usage-examples)
7. [Security Considerations](#security-considerations)
8. [Migration Guide](#migration-guide)

---

## 🎯 Project Overview

This is a **production-ready JWT authentication microservice** built with Spring Boot 3.5, providing:

### ✅ **Features**
- **JWT-based authentication** with access & refresh tokens
- **Role-based access control** (ROLE_ADMIN, ROLE_CLIENT)
- **Token lifecycle management** (creation, refresh, revocation)
- **User management** (registration, login, profile)
- **Standardized API responses** with error handling
- **Docker containerization** ready
- **Swagger/OpenAPI documentation**

### 🔄 **Dual API Structure**
The service maintains **two controllers** for different use cases:

1. **`/auth/*`** - **New, Production-Ready** endpoints (recommended)
2. **`/users/*`** - **Legacy** endpoints (backward compatibility)

---

## 🏗️ Architecture

### **Service Components**
```
JWT Auth Microservice
├── Controllers
│   ├── AuthController (/auth/*) - New production endpoints
│   └── UserController (/users/*) - Legacy endpoints
├── Services
│   ├── AuthService - Core authentication logic
│   ├── RefreshTokenService - Token management
│   └── UserService - User operations
├── Security
│   ├── JwtTokenProvider - JWT token handling
│   ├── JwtTokenFilter - Request filtering
│   └── WebSecurityConfig - Security configuration
├── Models
│   ├── AppUser - User entity
│   ├── RefreshToken - Token entity
│   └── AppUserRole - Role enum
└── Database
    ├── app_user - User table
    ├── app_user_app_user_roles - Roles mapping
    └── refresh_tokens - Token storage
```

### **Token Flow**
```
1. REGISTER/LOGIN → Get access_token + refresh_token
2. API CALLS → Use access_token (15 min expiry)
3. TOKEN EXPIRED → Use refresh_token to get new access_token
4. LOGOUT → Revoke all refresh tokens
```

---

## 📡 API Endpoints

### **🔥 NEW: AuthController (`/auth/*`) - Recommended**

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| `POST` | `/auth/register` | Register new user | ❌ |
| `POST` | `/auth/login` | Login with credentials | ❌ |
| `POST` | `/auth/refresh` | Refresh access token | ❌ |
| `GET` | `/auth/me` | Get current user info | ✅ |
| `POST` | `/auth/logout` | Logout (revoke tokens) | ✅ |
| `POST` | `/auth/revoke` | Revoke specific token | ✅ |

### **📚 LEGACY: UserController (`/users/*`) - Backward Compatibility**

| Method | Endpoint | Description | Auth Required | Role Required |
|--------|----------|-------------|---------------|---------------|
| `POST` | `/users/signin` | Login (returns JWT) | ❌ | - |
| `POST` | `/users/signup` | Register (returns JWT) | ❌ | - |
| `GET` | `/users/me` | Get current user | ✅ | ADMIN/CLIENT |
| `GET` | `/users/refresh` | Refresh JWT | ✅ | ADMIN/CLIENT |
| `GET` | `/users/{username}` | Get user by username | ✅ | ADMIN |
| `DELETE` | `/users/{username}` | Delete user | ✅ | ADMIN |

---

## 🚀 Setup & Deployment

### **Prerequisites**
- Java 17+
- MySQL 8.0+ or Docker
- Maven 3.6+

### **Option 1: Docker Compose (Recommended)**

```bash
# 1. Clone repository
git clone <repository-url>
cd spring-boot-jwt

# 2. Configure environment (optional)
cp .env.example .env
# Edit .env with your settings

# 3. Start services
docker-compose up -d

# 4. Verify
docker-compose logs app
curl http://localhost:8080/swagger-ui.html
```

### **Option 2: Local Development**

```bash
# 1. Setup MySQL database
mysql -u root -p
CREATE DATABASE auth_service_db;
CREATE USER 'auth_user'@'localhost' IDENTIFIED BY 'secure_password';
GRANT ALL PRIVILEGES ON auth_service_db.* TO 'auth_user'@'localhost';

# 2. Configure application.yml
# Set database connection and JWT secrets

# 3. Run application
./mvnw spring-boot:run

# 4. Access Swagger
http://localhost:8080/swagger-ui.html
```

### **Option 3: Production Deployment**

```bash
# 1. Build JAR
./mvnw clean package -DskipTests

# 2. Set environment variables
export JWT_SECRET=your-256-bit-secret
export DB_URL=jdbc:mysql://prod-db:3306/auth_db
export SPRING_PROFILES_ACTIVE=prod

# 3. Run
java -jar target/jwt-auth-service-*.jar
```

### **Default Test Users**
- **Admin**: `admin` / `admin123456` (ROLE_ADMIN)
- **Client**: `client` / `client123456` (ROLE_CLIENT)

---

## 🔗 Integration Guide

### **Step 1: Add as Dependency**

For other Spring Boot projects, add as a service dependency:

```xml
<!-- pom.xml -->
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>
```

### **Step 2: Create Feign Client**

```java
// AuthServiceClient.java
@FeignClient(name = "auth-service", url = "${auth.service.url}")
public interface AuthServiceClient {

    @PostMapping("/auth/login")
    AuthResponse login(@RequestParam String username, @RequestParam String password);

    @PostMapping("/auth/refresh")
    AuthResponse refresh(@RequestBody RefreshTokenRequest request);

    @GetMapping("/auth/me")
    UserResponseDTO getCurrentUser(@RequestHeader("Authorization") String token);
}
```

### **Step 3: Configure Application**

```yaml
# application.yml
auth:
  service:
    url: http://localhost:8080

feign:
  client:
    config:
      auth-service:
        connectTimeout: 5000
        readTimeout: 5000
```

### **Step 4: Use in Your Service**

```java
@Service
public class YourAuthService {

    @Autowired
    private AuthServiceClient authClient;

    public AuthResponse authenticate(String username, String password) {
        return authClient.login(username, password);
    }

    public UserResponseDTO getUserProfile(String accessToken) {
        return authClient.getCurrentUser("Bearer " + accessToken);
    }
}
```

### **Step 5: Handle Token Refresh**

```java
@Component
public class TokenRefreshService {

    @Autowired
    private AuthServiceClient authClient;

    public String refreshAccessToken(String refreshToken) {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken(refreshToken);

        AuthResponse response = authClient.refresh(request);
        return response.getAccessToken();
    }
}
```

---

## 💡 Usage Examples

### **1. User Registration & Login**

```bash
# Register new user
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john_doe",
    "email": "john@example.com",
    "password": "password123",
    "appUserRoles": ["ROLE_CLIENT"]
  }'

# Login
curl -X POST 'http://localhost:8080/auth/login?username=john_doe&password=password123'

# Response:
{
  "code": "SUCCESS",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
    "expiresIn": 900000,
    "user": {
      "id": 1,
      "username": "john_doe",
      "email": "john@example.com",
      "name": "John Doe",
      "isActive": true,
      "appUserRoles": ["ROLE_CLIENT"]
    }
  }
}
```

### **2. API Access with Token**

```bash
# Get user profile
curl -X GET http://localhost:8080/auth/me \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"

# Response:
{
  "code": "SUCCESS",
  "data": {
    "id": 1,
    "username": "john_doe",
    "email": "john@example.com",
    "name": "John Doe",
    "isActive": true,
    "createdAt": "2026-04-26T10:00:00",
    "lastLogin": "2026-04-26T10:30:00",
    "appUserRoles": ["ROLE_CLIENT"]
  }
}
```

### **3. Token Refresh**

```bash
# When access token expires (15 min)
curl -X POST http://localhost:8080/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "YOUR_REFRESH_TOKEN"}'

# Response: New access token + user data
```

### **4. Logout**

```bash
# Logout (revokes all refresh tokens)
curl -X POST http://localhost:8080/auth/logout \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

### **5. Admin Operations (Legacy)**

```bash
# Get all users (admin only)
curl -X GET http://localhost:8080/users/admin \
  -H "Authorization: Bearer ADMIN_ACCESS_TOKEN"

# Delete user (admin only)
curl -X DELETE http://localhost:8080/users/john_doe \
  -H "Authorization: Bearer ADMIN_ACCESS_TOKEN"
```

---

## 🔒 Security Considerations

### **Token Security**
- **Access tokens**: 15 minutes expiry (short-lived)
- **Refresh tokens**: 30 days expiry (long-lived, stored securely)
- **JWT secrets**: 256+ bits, environment variables only
- **HTTPS only**: Never transmit tokens over HTTP

### **Password Requirements**
- Minimum 8 characters
- Bcrypt hashing (cost factor 10)
- No plaintext storage

### **Role-Based Access**
- **ROLE_ADMIN**: Full system access
- **ROLE_CLIENT**: Standard user access
- Method-level security with `@PreAuthorize`

### **Production Security**
```yaml
# application-prod.yml
server:
  ssl:
    enabled: true
    key-store: classpath:keystore.jks

security:
  jwt:
    token:
      secret-key: ${JWT_SECRET}  # 256+ bit secret
      access-expiry: 900000      # 15 minutes
      refresh-expiry: 2592000000 # 30 days
```

### **Rate Limiting**
Consider implementing rate limiting for:
- Login attempts
- Token refresh requests
- API calls per user

---

## 🔄 Migration Guide

### **From Legacy to New Endpoints**

#### **Step 1: Update Client Code**

```java
// OLD (Legacy)
@PostMapping("/users/signin")
public String login(@RequestParam String username, @RequestParam String password)

// NEW (Production)
@PostMapping("/auth/login")
public AuthResponse login(@RequestParam String username, @RequestParam String password)
```

#### **Step 2: Handle Response Changes**

```java
// OLD: Plain JWT string
String token = userService.signin(username, password);

// NEW: Structured response with tokens
AuthResponse response = authService.authenticateUser(username, password);
String accessToken = response.getAccessToken();
String refreshToken = response.getRefreshToken();
```

#### **Step 3: Update Token Refresh Logic**

```java
// OLD: Simple refresh
String newToken = userService.refresh(username);

// NEW: Refresh token flow
RefreshTokenRequest request = new RefreshTokenRequest();
request.setRefreshToken(refreshToken);
AuthResponse newTokens = authService.refreshAccessToken(request);
```

#### **Step 4: Update Error Handling**

```java
// OLD: Plain string responses
return "User registered successfully";

// NEW: Structured ApiResponse
return ApiResponse.success(authResponse, "User registered successfully");
```

### **Gradual Migration Strategy**

1. **Phase 1**: Keep both controllers active
2. **Phase 2**: Update clients to use `/auth/*` endpoints
3. **Phase 3**: Deprecate `/users/*` endpoints
4. **Phase 4**: Remove legacy endpoints

### **Backward Compatibility**

The legacy `/users/*` endpoints remain functional for existing integrations, but new projects should use `/auth/*` endpoints for:

- ✅ Better error handling
- ✅ Token refresh support
- ✅ Standardized responses
- ✅ Production-ready features

---

## 🎯 Quick Start Checklist

### **For New Projects**
- [ ] Use `/auth/*` endpoints (not `/users/*`)
- [ ] Implement token refresh logic
- [ ] Store refresh tokens securely
- [ ] Handle token expiry gracefully
- [ ] Use HTTPS in production

### **For Existing Projects**
- [ ] Evaluate migration to `/auth/*` endpoints
- [ ] Update client code for new response format
- [ ] Implement refresh token storage
- [ ] Test all authentication flows

### **For Production**
- [ ] Set strong JWT secrets (256+ bits)
- [ ] Configure HTTPS
- [ ] Set up monitoring and logging
- [ ] Implement rate limiting
- [ ] Regular security audits

---

## 📞 Support

### **API Documentation**
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

### **Health Checks**
- **Application**: `http://localhost:8080/actuator/health`
- **Database**: Check MySQL connection status

### **Logs**
```bash
# Docker logs
docker-compose logs -f app

# Application logs
tail -f /path/to/application.log
```

---

## 🚀 Next Steps

1. **Start the service** using Docker Compose
2. **Explore the API** via Swagger UI
3. **Test authentication flows** with provided examples
4. **Integrate into your project** using the Feign client pattern
5. **Deploy to production** with proper security configurations

This microservice provides a solid foundation for authentication in distributed systems! 🎉

---

*Last updated: April 26, 2026*
*Version: 2.0 - Production Ready*
