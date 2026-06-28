# feature/authorization-server

This branch adds a **Spring Authorization Server** example on top of the existing Spring Security 7 / Spring Boot 4 demo.

## What's new

| File | Purpose |
|---|---|
| `AuthorizationServerConfig.java` | Configures the embedded authorization server, registers two in-memory OAuth2 clients, and generates a runtime RSA key pair for signing JWTs. |
| `AppSecurityConfig.java` | Application security chain – form login, user store, H2 console access. |
| `ResourceServerConfig.java` | A third filter chain that protects `/api/**` with JWT Bearer token validation. |
| `AlbumApiController.java` | Minimal REST API endpoint protected by the `albums.read` JWT scope. |
| `HomeController.java` | Renders the demo home page (`home.mustache`) for authenticated users. |
| `AuthorizationServerIntegrationTest.java` | Smoke tests covering discovery, JWKs, 401 protection, and form-login redirect. |

## Architecture – three filter chains

```
Order 0  ResourceServerConfig     → /api/**          (JWT Bearer)
Order 1  AuthorizationServerConfig → /oauth2/**, /.well-known/**
Order 2  AppSecurityConfig          → /**              (form login)
```

## Running the demo

```bash
# Start the application (authorization server + web app on the same port)
./mvnw spring-boot:run
# Default port: 9000  (see application.properties)
```

### Flow 1 – machine-to-machine (client_credentials)

```bash
# 1. Obtain a token
TOKEN=$(curl -s -X POST http://localhost:9000/oauth2/token \
  -u service-client:service-secret \
  -d "grant_type=client_credentials&scope=albums.read" | jq -r .access_token)

# 2. Call the protected API
curl -H "Authorization: Bearer $TOKEN" http://localhost:9000/api/albums | jq .
```

### Flow 2 – browser / authorization code + PKCE

Use Postman, Insomnia, or the [OAuth 2.0 Playground](https://oauth.com/playground/):

| Setting | Value |
|---|---|
| Client ID | `albums-client` |
| Client Secret | `albums-secret` |
| Authorization URL | `http://localhost:9000/oauth2/authorize` |
| Token URL | `http://localhost:9000/oauth2/token` |
| Scopes | `openid profile albums.read` |
| Redirect URI | `http://127.0.0.1:8080/authorized` |
| PKCE | enabled |

When prompted, log in as `alice / password` (or `admin / admin`).

### OIDC Discovery

```
http://localhost:9000/.well-known/openid-configuration
```

## Production checklist

- Replace the in-memory `RegisteredClientRepository` with a JPA-backed `JdbcRegisteredClientRepository`.
- Load the signing key from a secrets manager / key store instead of generating it at startup.
- Use a proper BCrypt-encoded `{bcrypt}...` client secret.
- Enable HTTPS and set the correct issuer URI.
