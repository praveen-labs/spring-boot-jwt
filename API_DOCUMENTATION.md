# API Documentation

## Authentication Service Endpoints

This authentication microservice provides RESTful endpoints for user registration, login, token refresh, and logout.

### Base URL
```
http://localhost:8080/auth
```

---

## Endpoints

### 1. Register User
**POST** `/auth/register`

Create a new user account and receive authentication tokens.

**Request Body:**
```json
{
  "username": "john_doe",
  "email": "john@example.com",
  "password": "password123",
  "name": "John Doe",
  "appUserRoles": ["ROLE_CLIENT"]
}
```

**Response (201 Created):**
```json
{
  "code": "SUCCESS",
  "message": "User registered successfully",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expiresIn": 900000,
    "user": {
      "id": 1,
      "username": "john_doe",
      "email": "john@example.com",
      "name": "John Doe",
      "isActive": true,
      "createdAt": "2026-04-26T13:20:00",
      "lastLogin": null,
      "appUserRoles": ["ROLE_CLIENT"]
    }
  },
  "timestamp": "2026-04-26T13:20:00"
}
```

**Error Response (422 Unprocessable Entity):**
```json
{
  "code": "UNPROCESSABLE_ENTITY",
  "message": "Username is already in use",
  "error": "Username is already in use",
  "timestamp": "2026-04-26T13:20:00"
}
```

---

### 2. Login User
**POST** `/auth/login`

Authenticate with username and password to get access and refresh tokens.

**Query Parameters:**
- `username` (string, required): User's username
- `password` (string, required): User's password

**Request:**
```
POST /auth/login?username=john_doe&password=password123
```

**Response (200 OK):**
```json
{
  "code": "SUCCESS",
  "message": "Login successful",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expiresIn": 900000,
    "user": {
      "id": 1,
      "username": "john_doe",
      "email": "john@example.com",
      "name": "John Doe",
      "isActive": true,
      "createdAt": "2026-04-26T13:20:00",
      "lastLogin": "2026-04-26T13:21:00",
      "appUserRoles": ["ROLE_CLIENT"]
    }
  },
  "timestamp": "2026-04-26T13:21:00"
}
```

**Error Response (422 Unprocessable Entity):**
```json
{
  "code": "UNPROCESSABLE_ENTITY",
  "message": "Invalid username/password supplied",
  "error": "Invalid username/password supplied",
  "timestamp": "2026-04-26T13:21:00"
}
```

---

### 3. Refresh Access Token
**POST** `/auth/refresh`

Get a new access token using a valid refresh token.

**Request Body:**
```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**Response (200 OK):**
```json
{
  "code": "SUCCESS",
  "message": "Token refreshed successfully",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "expiresIn": 900000,
    "user": {
      "id": 1,
      "username": "john_doe",
      "email": "john@example.com",
      "name": "John Doe",
      "isActive": true,
      "createdAt": "2026-04-26T13:20:00",
      "lastLogin": "2026-04-26T13:21:00",
      "appUserRoles": ["ROLE_CLIENT"]
    }
  },
  "timestamp": "2026-04-26T13:21:30"
}
```

**Error Response (401 Unauthorized):**
```json
{
  "code": "UNAUTHORIZED",
  "message": "Invalid or expired refresh token",
  "error": "Invalid or expired refresh token",
  "timestamp": "2026-04-26T13:21:30"
}
```

---

### 4. Get Current User
**GET** `/auth/me`

Get information about the currently authenticated user.

**Authentication:** Required (Bearer Token in Authorization header)

**Request:**
```
GET /auth/me
Authorization: Bearer <accessToken>
```

**Response (200 OK):**
```json
{
  "code": "SUCCESS",
  "message": "User retrieved successfully",
  "data": {
    "id": 1,
    "username": "john_doe",
    "email": "john@example.com",
    "password": "$2a$10$...",
    "name": "John Doe",
    "isActive": true,
    "createdAt": "2026-04-26T13:20:00",
    "lastLogin": "2026-04-26T13:21:00",
    "appUserRoles": ["ROLE_CLIENT"]
  },
  "timestamp": "2026-04-26T13:21:00"
}
```

**Error Response (401 Unauthorized):**
```json
{
  "code": "UNAUTHORIZED",
  "message": "Expired or invalid JWT token",
  "error": "Expired or invalid JWT token",
  "timestamp": "2026-04-26T13:21:00"
}
```

---

### 5. Logout User
**POST** `/auth/logout`

Revoke all refresh tokens for the current user (logout).

**Authentication:** Required (Bearer Token in Authorization header)

**Request:**
```
POST /auth/logout
Authorization: Bearer <accessToken>
```

**Response (200 OK):**
```json
{
  "code": "SUCCESS",
  "message": "Logout successful",
  "data": null,
  "timestamp": "2026-04-26T13:22:00"
}
```

---

### 6. Revoke Refresh Token
**POST** `/auth/revoke`

Revoke a specific refresh token.

**Authentication:** Required (Bearer Token in Authorization header)

**Request Body:**
```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**Response (200 OK):**
```json
{
  "code": "SUCCESS",
  "message": "Refresh token revoked successfully",
  "data": null,
  "timestamp": "2026-04-26T13:22:30"
}
```

---

## Authentication Token Usage

### Access Token (Short-lived)
- **Expiry:** 15 minutes (900,000 ms)
- **Used for:** Authenticating API requests
- **Header format:** `Authorization: Bearer <accessToken>`

### Refresh Token (Long-lived)
- **Expiry:** 30 days (2,592,000,000 ms)
- **Used for:** Obtaining a new access token without re-entering credentials
- **Stored in:** Database with revocation tracking

---

## Example Flow

### 1. Register
```bash
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john_doe",
    "email": "john@example.com",
    "password": "password123",
    "appUserRoles": ["ROLE_CLIENT"]
  }'
```

### 2. Login
```bash
curl -X POST 'http://localhost:8080/auth/login?username=john_doe&password=password123'
```

### 3. Access Protected API
```bash
curl -X GET http://localhost:8080/auth/me \
  -H "Authorization: Bearer <accessToken>"
```

### 4. Refresh Token
```bash
curl -X POST http://localhost:8080/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "<refreshToken>"}'
```

### 5. Logout
```bash
curl -X POST http://localhost:8080/auth/logout \
  -H "Authorization: Bearer <accessToken>"
```

---

## Error Codes

| Code | Status | Description |
|------|--------|-------------|
| SUCCESS | 200/201 | Operation completed successfully |
| VALIDATION_ERROR | 400 | Validation failed on request data |
| UNAUTHORIZED | 401 | Missing or invalid authentication token |
| ACCESS_DENIED | 403 | User lacks permission for the resource |
| NOT_FOUND | 404 | Resource not found |
| UNPROCESSABLE_ENTITY | 422 | Request data conflicts (e.g., duplicate username) |
| INTERNAL_SERVER_ERROR | 500 | Server error |

---

## Response Format

All endpoints return a standardized JSON response format:

```json
{
  "code": "SUCCESS|ERROR",
  "message": "Human-readable message",
  "data": {},
  "error": "Error message (if applicable)",
  "timestamp": "2026-04-26T13:20:00",
  "path": "/auth/endpoint"
}
```

