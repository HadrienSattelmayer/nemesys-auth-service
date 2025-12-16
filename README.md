# Nemesys Auth Service

Authentication service built with Java 17, Spring Boot 3, PostgreSQL, and Flyway.

## Requirements

- Java 17+
- Docker and Docker Compose
- Maven (or use the included Maven wrapper)

## Quick Start

### Running with Docker Compose

```bash
# Build and start all services (PostgreSQL + Auth Service)
docker compose up --build

# Or run in detached mode
docker compose up --build -d
```

The service will be available at `http://localhost:8080`.

### Running Locally (Development)

1. Start PostgreSQL:
```bash
docker compose up postgres -d
```

2. Run the application:
```bash
./mvnw spring-boot:run
```

### Running Tests

```bash
./mvnw test
```

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_HOST` | localhost | PostgreSQL host |
| `DB_PORT` | 5432 | PostgreSQL port |
| `DB_NAME` | nemesys_auth | Database name |
| `DB_USERNAME` | nemesys | Database username |
| `DB_PASSWORD` | nemesys123 | Database password |
| `JWT_SECRET` | (default dev key) | Secret key for JWT signing (min 256 bits) |
| `ACCESS_TOKEN_TTL_MINUTES` | 10 | Access token TTL in minutes |
| `REFRESH_TOKEN_TTL_DAYS` | 15 | Refresh token TTL in days |
| `INTERNAL_AUTH_TOKEN` | internal-secret-token | Token for internal endpoint authentication |

## API Endpoints

### POST /auth/login

Authenticate user with email and password.

**Request:**
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "password123"
  }'
```

**Response (200 OK):**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "abc123...",
  "expiresIn": 600
}
```

**Error Responses:**
- `401 Unauthorized` - Invalid email or password
- `403 Forbidden` - User account is blocked

### POST /auth/refresh

Refresh access token using a valid refresh token. The old refresh token is revoked and a new one is issued (rotation).

**Request:**
```bash
curl -X POST http://localhost:8080/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{
    "refreshToken": "your-refresh-token"
  }'
```

**Response (200 OK):**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "new-refresh-token...",
  "expiresIn": 600
}
```

**Error Responses:**
- `401 Unauthorized` - Invalid or expired refresh token

### POST /auth/logout

Revoke a refresh token. This endpoint is idempotent.

**Request:**
```bash
curl -X POST http://localhost:8080/auth/logout \
  -H "Content-Type: application/json" \
  -d '{
    "refreshToken": "your-refresh-token"
  }'
```

**Response (204 No Content)**

### GET /auth/introspect

Validate an access token and get user information. This is an internal endpoint protected by the `X-Internal-Auth` header.

**Request:**
```bash
curl -X GET "http://localhost:8080/auth/introspect?token=your-access-token" \
  -H "X-Internal-Auth: internal-secret-token"
```

**Response (200 OK) - Valid Token:**
```json
{
  "active": true,
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "roles": ["USER", "ADMIN"],
  "scopes": ["read", "write"],
  "exp": 1702736400
}
```

**Response (200 OK) - Invalid/Expired Token:**
```json
{
  "active": false,
  "userId": null,
  "roles": null,
  "scopes": null,
  "exp": null
}
```

**Error Responses:**
- `401 Unauthorized` - Missing or invalid `X-Internal-Auth` header

## JWT Token Structure

The access token is a JWT (HS256) containing:

```json
{
  "sub": "user-uuid",
  "email": "user@example.com",
  "roles": ["USER", "ADMIN"],
  "scopes": ["read", "write"],
  "iat": 1702735800,
  "exp": 1702736400
}
```

## Database Schema

### user_credential

| Column | Type | Description |
|--------|------|-------------|
| user_id | UUID | Primary key |
| email | VARCHAR(255) | Unique email |
| password_hash | VARCHAR(255) | BCrypt hashed password |
| status | VARCHAR(20) | ACTIVE or BLOCKED |
| roles | TEXT | Comma-separated roles |
| scopes | TEXT | Comma-separated scopes |
| created_at | TIMESTAMP | Creation timestamp |
| updated_at | TIMESTAMP | Last update timestamp |

### refresh_token

| Column | Type | Description |
|--------|------|-------------|
| id | UUID | Primary key |
| user_id | UUID | Foreign key to user_credential |
| token_hash | VARCHAR(255) | SHA-256 hash of the token |
| expires_at | TIMESTAMP | Expiration timestamp |
| revoked_at | TIMESTAMP | Revocation timestamp (nullable) |
| created_at | TIMESTAMP | Creation timestamp |
| replaced_by_token_id | UUID | ID of the replacement token (for rotation) |

## Testing the Service

### 1. Create a test user

First, connect to the database and create a test user:

```bash
# Connect to PostgreSQL
docker exec -it nemesys-postgres psql -U nemesys -d nemesys_auth

# Insert a test user (password: password123)
INSERT INTO user_credential (email, password_hash, status, roles, scopes)
VALUES (
  'test@example.com',
  '$2b$12$gn9dn0Ry89mJ49TYL7q8EOBwWoHurgjQH42pkTBxmHfA80NWs32ua',
  'ACTIVE',
  'USER,ADMIN',
  'read,write'
);
```

### 2. Test login

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "test@example.com", "password": "password123"}'
```

### 3. Test refresh (use the refreshToken from login response)

```bash
curl -X POST http://localhost:8080/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "YOUR_REFRESH_TOKEN"}'
```

### 4. Test introspect (use the accessToken from login response)

```bash
curl -X GET "http://localhost:8080/auth/introspect?token=YOUR_ACCESS_TOKEN" \
  -H "X-Internal-Auth: internal-secret-token"
```

### 5. Test logout

```bash
curl -X POST http://localhost:8080/auth/logout \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "YOUR_REFRESH_TOKEN"}'
```

## Security Notes

- Refresh tokens are stored as SHA-256 hashes in the database
- Passwords are hashed using BCrypt
- Access tokens are signed using HS256
- The `/auth/introspect` endpoint requires the `X-Internal-Auth` header
- Refresh token rotation is enforced on every refresh
