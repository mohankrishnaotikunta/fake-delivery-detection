# Fake Product Delivery Detection System

[![CI](https://github.com/mohankrishnaotikunta/fake-delivery-detection/actions/workflows/ci.yml/badge.svg)](https://github.com/mohankrishnaotikunta/fake-delivery-detection/actions/workflows/ci.yml) [![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

Tamper-proof package verification. A seller signs each package; delivery agents and customers scan its QR code;
the backend verifies the signature and logs every scan.

**Stack:** Java 21 Â· Spring Boot 3 Â· Spring Security + JWT Â· MongoDB Â· React (Vite) Â· JUnit 5 & Mockito Â· ZXing

## Workflow
| Role | Does | Endpoint |
|---|---|---|
| Seller | Creates package, signs hash, prints QR | `POST /api/packages`, `GET /api/packages/{id}/qr` |
| Delivery agent | Scans QR in transit (stage `IN_TRANSIT`) | `POST /api/scans` |
| Customer | Scans on arrival (stage `ARRIVAL`, marks `DELIVERED`) | `POST /api/scans` |
| Any signed-in user | Audit log (sellers: their packages; others: their own scans) | `GET /api/audit` |

Auth: `POST /api/auth/register`, `POST /api/auth/login` â†’ JWT (Bearer).

## How verification works
1. `hash = SHA-256(length-prefixed package fields)`; `signature = HMAC-SHA256(server secret, id:hash)`.
2. QR text: `DVS1.{id}.{hash}.{signature}`.
3. On scan: (a) signature valid? (b) package exists? (c) stored record still hashes to the signed hash?
   Failing any step â‡’ `TAMPERED` with a reason (`SIGNATURE_INVALID`, `PACKAGE_NOT_FOUND`, `HASH_MISMATCH`, `MALFORMED_QR`).
4. Every scan, genuine or not, is written to an append-only audit collection. The scan stage comes from the JWT role, never the client.

Security notes: stateless JWT, BCrypt passwords, constant-time comparisons, role rules in `SecurityConfig`,
sellers get 404 for other sellers' packages, same error for unknown user / wrong password, secrets via env vars (min 32 chars enforced).

## Run
```bash
cp .env.example .env     # set JWT_SECRET and SIGNING_SECRET
docker compose up --build   # UI http://localhost:3000, API http://localhost:8080
```
Dev without Docker: run MongoDB locally, then `cd backend && ./mvnw spring-boot:run` and `cd frontend && npm install && npm run dev`.

## Automated checks
```powershell
./scripts/check.ps1          # backend tests + frontend tests + build  (./scripts/check.sh on Linux/macOS)
./scripts/check.ps1 -E2E     # + MongoDB in Docker, boots the API, runs scripts/smoke.mjs
```
CI (`.github/workflows/ci.yml`) runs backend tests, frontend tests/build and the live smoke test against a Mongo service on every push/PR.
