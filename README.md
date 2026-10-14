# VulnClinic

An **intentionally vulnerable** healthcare patient-portal web application for evaluating DAST tools.
React single-page front end, Spring Boot (Java 17) REST back end, in-memory database.

All data is synthetic. **Never deploy this application, and never expose it to a shared or public network.**

## Run

Requires Docker.

```bash
docker compose up --build
```

The app is then available at <http://127.0.0.1:8080>. The port is bound to loopback only. The
container runs read-only, as a non-root user, with all Linux capabilities dropped. State lives in memory,
so restarting the container resets everything to the seeded data.

If you build behind a TLS-inspecting proxy, give Docker the URL of your proxy's CA chain (PEM):

```bash
CA_CERT_URL=<url-to-ca-chain.pem> docker compose up --build
```

Settings (environment variables):

| Variable | Default | Purpose |
|---|---|---|
| `LAB_ALLOW_PRIVATE_NETWORKS` | `false` | Whether the server's own outbound requests may reach private network ranges. Leave `false` unless you are inside a throwaway network. |

Run it in the container. Do not start the Java process directly on a machine that holds credentials in
its environment.

## Test accounts

All accounts use the same password: `Clinic#Lab2026`

| Username | Role | Notes |
|---|---|---|
| `alice.patient` | PATIENT | patient id 1 |
| `bob.patient` | PATIENT | patient id 2 |
| `carmen.patient` | PATIENT | patient id 3 |
| `nina.nurse` | NURSE | Cardiology |
| `nate.nurse` | NURSE | Oncology |
| `dr.david` | DOCTOR | Cardiology, **TOTP required** |
| `dr.dana` | DOCTOR | Oncology |
| `billing.bill` | BILLING | |
| `admin` | ADMIN | **TOTP required** |

TOTP secrets (base32, SHA-1, 6 digits, 30 second step), for authenticator apps or scanner MFA settings:

| Username | Secret |
|---|---|
| `dr.david` | `JBSWY3DPEHPK3PXP` |
| `admin` | `GEZDGNBVGY3TQOJQ` |

## Configuring a scanner

- **Start URL:** `http://127.0.0.1:8080/` (single-page app with client-side routes).
- **API description:** OpenAPI 3 at `/v3/api-docs`, Swagger UI at `/swagger-ui.html`. Authenticated calls use a bearer token.
- **Login:** `POST /api/auth/login` with JSON `{"username": "...", "password": "..."}`. The response contains
  `token` and `mfaRequired`. Send the token as `Authorization: Bearer <token>`.
- **Second factor:** when `mfaRequired` is true, call `POST /api/auth/mfa/verify` with JSON `{"code": "123456"}`
  using the token from the login step. The response contains a new token to use from then on.
- **Roles:** the portal has patient, nurse, doctor, billing and admin views. Testing with several roles gives
  a more complete picture than a single account.
- **Reset:** restart the container to restore the seeded data between runs.

## Development

Front end: `cd frontend && npm install && npm run dev` (proxies API calls to port 8080).
Back end: JDK 17 and Maven, `cd backend && mvn spring-boot:run`. Prefer the container for anything beyond
local development.
