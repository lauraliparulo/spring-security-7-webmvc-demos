# Spring Security 7 – Web MVC Demo (MFA with OTP)

This project demonstrates **Spring Security 7 Multi-Factor Authentication** using a one-time token (OTP/TOTP) as the second factor, backed by an in-memory user store. It is based on examples from *"Learning Spring Boot 3.0"* by Packt Publishing.

---

## Prerequisites

- Java 21+
- Maven 3.9+
- Node.js & npm (for the React frontend)
- Docker (optional, required for Testcontainers-based integration tests)

---

## Getting Started

1. **Install frontend dependencies** (downloads Node modules defined in `package.json`):

   ```bash
   mvn generate-resources
   ```

2. **Build the project**:

   ```bash
   mvn install
   ```

3. **Run the application**:

   Launch the `SpringSecurityDemoApplication` class from your IDE, or:

   ```bash
   mvn spring-boot:run
   ```

   The app starts at `http://localhost:8080`.

---

## Test Users

The following in-memory users are pre-configured in `UserManagementSecurityConfig`:

| Username | Password | Role       | Password Encoding | Permissions     |
|----------|----------|------------|-------------------|-----------------|
| `alice`  | `password` | `USER`   | SHA-256           | READ, WRITE     |
| `bob`    | `password` | `USER`   | Plain (noop)      | READ only       |
| `admin`  | `pass`     | `ADMIN`  | BCrypt            | Admin page      |

> **Note:** `alice` and `bob` are regular users; only `admin` can access `/admin`.

---

## MFA Login Workflow

This branch (`mfa-otp-simple`) enforces **two-factor authentication**: password (Factor 1) + OTP (Factor 2). Both factors must be satisfied before access is granted.

```
1.  GET  /register        → Enter your username to generate a TOTP secret
2.  GET  /qr              → Scan the QR code with an authenticator app (e.g. Google Authenticator)
3.  POST /login           → Submit username + password  →  grants FACTOR_PASSWORD authority
4.       Spring redirects → /otp
5.  POST /login/otp       → Submit the 6-digit OTP     →  grants FACTOR_OTT authority
6.       Access granted ✅ → redirected to /
```

> **Important:** You must complete step 1–2 **before** attempting to log in, so that the app has a TOTP secret for your username.

---

## Running Tests

```bash
mvn test
```

**Docker note (Linux/Ubuntu):** If the Docker daemon is running but Testcontainers tests fail, add your user to the `docker` group:

```bash
sudo groupadd docker
sudo gpasswd -a $USER docker
sudo service docker restart
sudo chmod 666 /var/run/docker.sock
```

---

## Key Classes

| Class | Purpose |
|-------|---------|
| `SecurityConfig` | Main security filter chain, MFA configuration |
| `UserManagementSecurityConfig` | In-memory users and delegating password encoder |
| `LoginController` | Handles OTP submission (`POST /login/otp`) |
| `QRRegistrationController` | Generates TOTP secrets and QR codes |
| `CustomAuthenticationSuccessHandler` | Routes to OTP page after password factor |
| `CustomOneTimeTokenService` | Stores and validates one-time tokens |

----



-------------------
Workflow



/register → generate secret
↓
/qr → scan QR
↓
/login → PASSWORD → FACTOR_PASSWORD
↓
Spring redirects → /login/ott
↓
Enter OTP → FACTOR_OTT
↓
ACCESS GRANTED ✅