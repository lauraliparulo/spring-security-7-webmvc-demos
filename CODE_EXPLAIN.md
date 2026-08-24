# OAuth2 server code explained

A walkthrough of the OAuth2 server code, class by class. The whole thing is one
Spring Boot app playing three roles, wired by three `SecurityFilterChain` beans
plus the authorization server's supporting beans.

## The heart: `AuthorizationServerConfig`

This is "the OAuth2 server." It has five beans.

### 1. The authorization-server filter chain

`AuthorizationServerConfig.java` (`authorizationServerSecurityFilterChain`):

```java
OAuth2AuthorizationServerConfigurer authorizationServerConfigurer =
    new OAuth2AuthorizationServerConfigurer();
RequestMatcher endpointsMatcher = authorizationServerConfigurer.getEndpointsMatcher();

http
    .securityMatcher(endpointsMatcher)
    .with(authorizationServerConfigurer, as -> as.oidc(Customizer.withDefaults()))
    .authorizeHttpRequests(a -> a.anyRequest().authenticated())
    .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(
        new LoginUrlAuthenticationEntryPoint("/login"),
        new MediaTypeRequestMatcher(MediaType.TEXT_HTML)))
    .oauth2ResourceServer(rs -> rs.jwt(Customizer.withDefaults()));
```

- `OAuth2AuthorizationServerConfigurer` registers all the standard OAuth2/OIDC
  endpoints: `/oauth2/authorize`, `/oauth2/token`, `/oauth2/jwks`,
  `/.well-known/openid-configuration`, `/userinfo`, etc.
- `getEndpointsMatcher()` returns a matcher that covers exactly those endpoints.
  Passing it to `securityMatcher(...)` is the critical line — it scopes this chain
  so it *only* handles OAuth2 endpoints and doesn't swallow the rest of the app.
  (Without it, this `@Order(1)` chain matches everything and shadows the app chain.)
- `.oidc(...)` turns on OpenID Connect (adds the discovery doc and `/userinfo`).
- `exceptionHandling(...)`: if an unauthenticated **browser** (a `text/html`
  request) hits `/oauth2/authorize`, redirect it to `/login`. Non-browser callers
  (the token endpoint) get a `401` instead of an HTML redirect.
- `.oauth2ResourceServer(jwt)` here lets the server's own `/userinfo` endpoint
  accept the access tokens it issued.

### 2. Registered clients — who's allowed to ask for tokens

A `RegisteredClientRepository` (in-memory) with two clients representing the two
classic flows:

- **`albums-client`** — `authorization_code` + `refresh_token`, with
  `requireProofKey(true)` (PKCE) and `requireAuthorizationConsent(true)`. This is
  the flow for a user logging in through a browser via a separate front-end app.
  It has a redirect URI, OIDC scopes (`openid`, `profile`) and
  `albums.read`/`albums.write`.
- **`service-client`** — `client_credentials`, scope `albums.read` only. This is
  machine-to-machine: no user, the service authenticates as itself. It accepts
  both `client_secret_basic` and `client_secret_post`.

Client secrets use the `{noop}` prefix (plain text) for the demo —
`DelegatingPasswordEncoder` reads that prefix and skips hashing. In production
you'd use `{bcrypt}`.

### 3. The signing keys — `jwkSource`

```java
KeyPair keyPair = generateRsaKeyPair();          // RSA 2048
RSAKey rsaKey = new RSAKey.Builder(publicKey).privateKey(privateKey).keyID(...).build();
return new ImmutableJWKSet<>(new JWKSet(rsaKey));
```

Access tokens are **JWTs signed with RS256**. The private key signs them; the
public key is published at `/oauth2/jwks` so anyone (including this app's own
resource server) can verify the signature. Because the pair is generated fresh at
startup, tokens don't survive a restart — fine for a demo, but in production you'd
load a persistent key.

### 4. `jwtDecoder`

```java
return OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
```

This is the shared link between the two servers: it builds a decoder from the
*same* JWK source that signs tokens. The resource server picks up this bean to
validate incoming tokens — which is why signing and validation "just work" in one
process.

### 5. `authorizationServerSettings`

Sets the **issuer** (`http://localhost:9000`) — the `iss` claim stamped into every
token and advertised in the discovery document. Note this is independent of the
actual listen port.

## The API guard: `ResourceServerConfig`

```java
http.securityMatcher("/api/**")
    .authorizeHttpRequests(auth -> auth
        .requestMatchers(HttpMethod.GET,  "/api/albums/**").hasAuthority("SCOPE_albums.read")
        .requestMatchers(HttpMethod.POST, "/api/albums/**").hasAuthority("SCOPE_albums.write")
        .anyRequest().authenticated())
    .oauth2ResourceServer(rs -> rs.jwt(Customizer.withDefaults()));
```

- `@Order(0)` + `securityMatcher("/api/**")` → this chain runs first and only for
  the API.
- `.oauth2ResourceServer(jwt)` installs the `BearerTokenAuthenticationFilter`: it
  pulls the `Authorization: Bearer <jwt>` header, verifies it with the
  `JwtDecoder` bean, and turns the token's `scope` claim into `SCOPE_*`
  authorities.
- Then the matchers enforce scopes: `GET` needs `SCOPE_albums.read`, `POST` needs
  `SCOPE_albums.write`. A read-only token doing a `POST` gets `403`.

## The web app: `AppSecurityConfig`

`@Order(2)`, no `securityMatcher` → the catch-all for everything the other two
chains didn't claim. It enables form login (the `/login` page the auth server
redirects to), permits the H2 console, and requires authentication elsewhere. It
also declares the in-memory users (`alice`, `admin`) and the `PasswordEncoder`
used for both user and client secrets.

## Putting it together — two request flows

**Machine-to-machine:** `service-client` POSTs to `/oauth2/token` with
`grant_type=client_credentials` → auth-server chain authenticates the client,
mints a signed JWT with scope `albums.read` → client calls `GET /api/albums` with
`Bearer <jwt>` → resource-server chain verifies the signature and the scope →
`ApiController` returns data.

**Browser (user):** the front-end sends the user to `/oauth2/authorize` (with
PKCE) → not logged in, so the auth-server redirects to `/login` (app chain) →
after login, the consent screen → on approval, the browser is redirected back to
the client's `redirect_uri` with a `?code=...` → the client exchanges that code
(plus the PKCE `code_verifier`) at `/oauth2/token` for tokens.

The one subtlety worth remembering: the three chains are ordered 0 → 1 → 2 and
each is scoped by a `securityMatcher` (except the order-2 catch-all), so a request
is handled by exactly one chain — the first whose matcher matches.
