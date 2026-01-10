# Keycloak Configuration for EcoChain

## Realm Configuration

Create a new realm named **"EcoChain"** in Keycloak Admin Console.

## Client Configuration

### Backend Client (`ecochain-backend-client`)

- **Client ID**: `ecochain-backend-client`
- **Client Protocol**: `openid-connect`
- **Access Type**: `confidential`
- **Standard Flow Enabled**: `ON`
- **Direct Access Grants Enabled**: `ON` (for login endpoint)
- **Valid Redirect URIs**: 
  - `http://localhost:3000/*` (frontend)
  - `http://localhost:8080/*` (gateway)
- **Web Origins**: `+`
- **Service Accounts Enabled**: `OFF`
- **Authorization Enabled**: `OFF`

**Client Credentials** (generate after creating client):
- Client Secret: `<will be generated>`

## Role Configuration

Create the following **Realm Roles**:

| Role Name | Description |
|-----------|-------------|
| `app_admin` | Full access to all resources |
| `app_user` | Can create projects and view data |
| `app_auditor` | Read-only access to reports |

## Protocol Mapper Configuration

To include roles in JWT access tokens, configure the following protocol mapper for the client:

### Protocol Mapper Details

- **Mapper Type**: `User Realm Role`
- **Name**: `realm-roles-mapper`
- **Realm Role Prefix**: (leave empty)
- **Token Claim Name**: `roles`
- **Claim JSON Type**: `String`
- **Multivalued**: `ON`
- **Add to ID token**: `OFF`
- **Add to access token**: `ON` ✓ (CRITICAL)
- **Add to userinfo**: `ON`

This mapper will add the user's roles to the JWT access token under the `roles` claim, allowing microservices to read them.

## User Creation

When creating users in the realm:
1. Create user with username, email, and credentials
2. Assign appropriate roles from the "Role Mappings" tab
3. Verify user is in "Required User Actions: NONE" for active status

## Environment Variables

Keycloak connection details (for microservices):

```
KEYCLOAK_ISSUER_URI=http://localhost:8080/realms/ecochain
KEYCLOAK_JWK_SET_URI=http://localhost:8080/realms/ecochain/protocol/openid-connect/certs
```

## Docker Compose Reference

```yaml
keycloak:
  image: quay.io/keycloak/keycloak:latest
  ports:
    - "8080:8080"
  environment:
    KEYCLOAK_ADMIN: admin
    KEYCLOAK_ADMIN_PASSWORD: admin
    KC_DB: postgres
    KC_DB_URL: jdbc:postgresql://keycloak-db:5432/keycloak
    KC_DB_USERNAME: keycloak
    KC_DB_PASSWORD: keycloak
    KC_HOSTNAME: localhost
    KC_HOSTNAME_PORT: 8080
    KC_HOSTNAME_STRICT: false
    KC_HOSTNAME_STRICT_HTTPS: false
  command: start-dev
```

## Testing Authentication

Test the realm setup:
1. Access: http://localhost:8080/realms/ecochain/.well-known/openid-configuration
2. Verify JWK Set: http://localhost:8080/realms/ecochain/protocol/openid-connect/certs
