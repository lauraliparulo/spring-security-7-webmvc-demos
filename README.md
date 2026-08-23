# Spring Authorization Server demo (`oauth2-server` branch)

A Spring Boot 4 / Spring Security 7 application that acts as an **OAuth2 / OIDC
Authorization Server**, an **OAuth2 Resource Server**, and a small album web app,
all in one process.

## Architecture

Three ordered `SecurityFilterChain`s (see `de.demo.config`):

| Order | Bean | Scope (`securityMatcher`) | Purpose |
|------:|------|---------------------------|---------|
| 0 | `ResourceServerConfig` | `/api/**` | Protects the album REST API with JWT bearer tokens + scopes |
| 1 | `AuthorizationServerConfig` | OAuth2/OIDC endpoints only | Issues authorization codes and JWT access tokens |
| 2 | `AppSecurityConfig` | everything else | Form login for the web UI, H2 console |

Keys are generated in-memory at startup (`JWKSource`), so tokens do not survive a
restart. Registered clients and users are in-memory — replace with JPA-backed
stores for production.

### Users (in-memory)

| Username | Password | Roles |
|----------|----------|-------|
| `alice`  | `password` | USER |
| `admin`  | `admin`    | USER, ADMIN |

### Registered clients

| client_id | secret | grant types | scopes | notes |
|-----------|--------|-------------|--------|-------|
| `albums-client`  | `albums-secret`  | authorization_code, refresh_token | openid, profile, albums.read, albums.write | PKCE + consent required |
| `service-client` | `service-secret` | client_credentials | albums.read | machine-to-machine |

## Run

```bash
./mvnw spring-boot:run
```

The server starts on **port 9000** (`server.port` in `application.properties`),
issuer `http://localhost:9000`.

> If port 9000 is unavailable on your machine (some agents/tools reserve it),
> start on another port, e.g. 9001:
> `./mvnw spring-boot:run "-Dspring-boot.run.jvmArguments=-Dserver.port=9001"`
> The issuer claim stays `http://localhost:9000` regardless of the listen port,
> which is fine for local testing. The examples below use port 9001.

## Test

Examples are given for **bash** (Git Bash / macOS / Linux) and **PowerShell**.
In PowerShell `curl` is an alias for `Invoke-WebRequest`, so the `curl` flags below
do not work there — use the `Invoke-RestMethod` form (or call `curl.exe` explicitly).

Discovery document:

```bash
curl http://localhost:9001/.well-known/openid-configuration
```

```powershell
Invoke-RestMethod http://localhost:9001/.well-known/openid-configuration
```

### Machine-to-machine (client_credentials)

Request a token — bash:

```bash
curl -u service-client:service-secret \
  -d "grant_type=client_credentials&scope=albums.read" \
  http://localhost:9001/oauth2/token
```

PowerShell (uses `client_secret_post`, which also avoids header-stripping proxies):

```powershell
$resp = Invoke-RestMethod -Uri http://localhost:9001/oauth2/token -Method Post -Body @{
  grant_type    = 'client_credentials'
  client_id     = 'service-client'
  client_secret = 'service-secret'
  scope         = 'albums.read'
}
$resp.access_token
```

Call the protected API with the returned access token — bash:

```bash
curl -H "Authorization: Bearer <ACCESS_TOKEN>" http://localhost:9001/api/albums
```

PowerShell:

```powershell
Invoke-RestMethod -Uri http://localhost:9001/api/albums -Headers @{ Authorization = "Bearer $($resp.access_token)" }
```

- `GET  /api/albums` requires scope `albums.read`  → 200
- `POST /api/albums` requires scope `albums.write` → 403 with a read-only token

### Browser (authorization_code + PKCE)

`albums-client` requires PKCE, so generate a `code_verifier` / `code_challenge`
pair, then open (all on one line):

```
http://localhost:9001/oauth2/authorize?response_type=code&client_id=albums-client&scope=openid%20albums.read&redirect_uri=http://127.0.0.1:8080/authorized&code_challenge=<CHALLENGE>&code_challenge_method=S256
```

You will be redirected to `/login`, then to the consent screen; after approving,
the browser is redirected to the `redirect_uri` with `?code=...`. Exchange that
code (plus the `code_verifier`) at `/oauth2/token` using HTTP Basic client auth.
The `redirect_uri` points at a client app you provide — this repo is the
authorization/resource server only.

## Notes

- `management.endpoints.web.exposure.include=health,info`; `/actuator/health` is
  public, everything else requires a logged-in user.
- H2 console is at `/h2-console` (permitAll for the demo).
- Corporate network agents (e.g. Zscaler) may intercept localhost and strip the
  `Authorization` header, which breaks `client_secret_basic`. `service-client`
  therefore also accepts `client_secret_post` (credentials in the POST body).



-------------

Powershell

 $resp = Invoke-RestMethod -Uri http://localhost:9001/oauth2/token -Method Post -Body @{ grant_type='client_credentials'; client_id='service-client'; client_secret='service-secret'; scope='albums.read' }; $resp.access_token

 Invoke-RestMethod -Uri http://localhost:9001/api/albums -Headers @{ Authorization = "Bearer $($resp.access_token)" }