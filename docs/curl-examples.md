# cURL Examples for EcoChain Authentication

## 1. Register a New User

```bash
curl -X POST http://localhost:8081/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "testuser@example.com",
    "password": "SecurePass123!",
    "firstName": "Test",
    "lastName": "User"
  }'
```

**Expected Response (201 Created):**
```json
{
  "userId": "http://localhost:8080/admin/realms/ecochain/users/abc123",
  "username": "testuser",
  "message": "User created successfully"
}
```

## 2. Login and Get Token

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "SecurePass123!"
  }'
```

**Expected Response (200 OK):**
```json
{
  "accessToken": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 300
}
```

## 3. Access Protected Endpoint with Token

After obtaining the access token, use it to access protected resources:

```bash
TOKEN="<your-access-token-from-login>"

curl -X GET http://localhost:8080/api/calculation/projects \
  -H "Authorization: Bearer $TOKEN"
```

## 4. Access Protected Endpoint via Gateway (Recommended)

The gateway relays the token to downstream services:

```bash
TOKEN="<your-access-token-from-login>"

curl -X GET http://localhost:8080/api/calculation/projects \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"
```

## 5. Direct Keycloak Token Request (Admin/Testing Only)

For testing purposes, you can request a token directly from Keycloak:

```bash
curl -X POST http://localhost:8080/realms/ecochain/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=ecochain-backend-client" \
  -d "client_secret=<your-client-secret>" \
  -d "username=testuser" \
  -d "password=SecurePass123!"
```

## 6. Decode and Verify JWT Token

To inspect the contents of your JWT token:

```bash
TOKEN="<your-access-token>"

echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.'
```

**Expected JWT Claims (decoded):**
```json
{
  "exp": 1704844800,
  "iat": 1704844500,
  "sub": "testuser",
  "realm_access": {
    "roles": ["app_user"]
  },
  "email": "testuser@example.com",
  "preferred_username": "testuser"
}
```

## 7. Refresh Token

Use the refresh token to obtain a new access token:

```bash
REFRESH_TOKEN="<your-refresh-token-from-login>"

curl -X POST http://localhost:8081/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\": \"$REFRESH_TOKEN\"}"
```

## 8. Test Role-Based Access

Create users with different roles and test access control:

```bash
# Admin user (app_admin role)
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "AdminPass123!"}'

# Regular user (app_user role)
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "regularuser", "password": "UserPass123!"}'

# Auditor (app_auditor role)
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "auditor", "password": "AuditPass123!"}'
```

## 9. Test CORS Configuration

Test that CORS headers are properly configured:

```bash
curl -X OPTIONS http://localhost:8080/api/calculation/projects \
  -H "Origin: http://localhost:3000" \
  -H "Access-Control-Request-Method: GET" \
  -H "Access-Control-Request-Headers: Authorization" \
  -v
```

**Expected Response Headers:**
```
Access-Control-Allow-Origin: http://localhost:3000
Access-Control-Allow-Credentials: true
Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS, PATCH
Access-Control-Allow-Headers: *
Access-Control-Max-Age: 3600
```

## 10. Health Check

Check if all services are running:

```bash
# Gateway health
curl http://localhost:8080/actuator/health

# Auth service health
curl http://localhost:8081/actuator/health

# Calculation service health
curl http://localhost:8082/actuator/health

# Reporting service health
curl http://localhost:8083/actuator/health
```

## Notes

- Replace `<your-access-token-from-login>` with the actual token value
- Replace `<your-client-secret>` with the Keycloak client secret
- The gateway runs on port 8080, auth service on 8081, calculation service on 8082
- JWT tokens typically expire after 5 minutes (300 seconds) by default
- Always use HTTPS in production environments
- Store credentials securely (use environment variables or vaults)
