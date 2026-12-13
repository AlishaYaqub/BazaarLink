# BazaarLink — Pakistani C2C E-Commerce Marketplace

BazaarLink is a full-stack Customer-to-Customer (C2C) marketplace built with **React 19 + Vite + Redux Toolkit + Tailwind CSS v4 + MUI DataGrid** on the frontend, and **Spring Boot 4 (Java 21) + Spring Security (JWT) + PostgreSQL 17** on the backend.

## Key Features
- **C2C Only Commerce Model**: Individual sellers list new or pre-owned products (`STR-*`), buyers browse/filter/negotiate prices (`OFR-*` Offer/Counter/Accept), check out in `PKR` via **Cash on Delivery (COD)** or **BazaarLink Sandbox Card Gateway**, and sellers fulfil their own items step-by-step.
- **Assignment 01 `/api/v1` API (`E-01`..`E-08`)**: Idempotent checkout (`Idempotency-Key`), atomic stock reservation (`quantity >= 0`), 30-minute card expiry with `REQUIRES_NEW` stock restoration, HMAC-SHA256 webhook verification (`X-Gateway-Signature`), strict error envelopes `{error:{code,message,requestId}}`, and role-scoped responses (`OrderDto` / `SellerOrderDto`).
- **Role-Based Dashboards**:
  - **Buyer (`/profile`)**: Saved Pakistani delivery addresses (`ADR-*`), cart, checkout, order history, order cancellation, card sandbox payment, and negotiated offers.
  - **Seller (`/seller`)**: Isolated store metrics, own-store listings (`PRD-*`), image upload, buyer offer responses, and own-store item fulfilment (`PENDING -> PROCESSING -> SHIPPED -> DELIVERED`).
  - **Administrator (`/admin`)**: Platform analytics, user activation/deactivation, seller/store onboarding, product moderation, category management, all-order control, payment oversight, and security audit logs.

## Demo Accounts
| Role | Username | Password | Scope |
|---|---|---|---|
| Buyer 1 | `cust1` | `Cust1@2026` | `CUST-1` (Lahore/Rawalpindi `ADR-301`) |
| Buyer 2 | `cust2` | `Cust2@2026` | `CUST-2` (Lahore `ADR-302`) |
| Seller A | `sellera` | `SellerA@2026` | `STR-A` (Lahore Heritage & Lifestyle) |
| Seller B | `sellerb` | `SellerB@2026` | `STR-B` (Karachi Tech & Gear Hub) |
| Admin | `admin1` | `Admin@2026` | Full platform oversight |

## Local Setup & Execution (`D:\ECOMMERCE_BAZZAARLINK_PROJECT`)

### Prerequisites
- Java 21 or 22 (`JAVA_HOME`)
- Node.js 18+ / npm
- PostgreSQL 17 (configured in `Database/pgsql`)

### Quick Start (Recommended)
1. Review `.env.example` templates in `sb-ecom/.env.example` and `ecom-frontend/.env.example`.
2. Start everything (PostgreSQL 17 + Backend API `:8080` + Vite Frontend `:5173`):
   ```powershell
   & "D:\ECOMMERCE_BAZZAARLINK_PROJECT\start-local.ps1"
   ```
3. Access locally:
   - **Marketplace UI**: `http://localhost:5173`
   - **Backend Health**: `http://localhost:8080/api/v1/health`
   - **Swagger / OpenAPI**: `http://localhost:8080/swagger-ui.html`
4. Reset demo data cleanly:
   ```powershell
   & "D:\ECOMMERCE_BAZZAARLINK_PROJECT\stop-local.ps1"
   & "D:\ECOMMERCE_BAZZAARLINK_PROJECT\Database\reset-demo-db.ps1"
   & "D:\ECOMMERCE_BAZZAARLINK_PROJECT\start-local.ps1"
   ```

## Running Tests (`TC-01` to `TC-59` + Security & C2C Suite)
Ensure PostgreSQL 17 is running (`Database/start-db.ps1`), then run:
```powershell
cd D:\ECOMMERCE_BAZZAARLINK_PROJECT\BazaarLink\sb-ecom
.\mvnw.cmd "-Dmaven.repo.local=D:\ECOMMERCE_BAZZAARLINK_PROJECT\.m2\repository" test
```
All tests run isolated against the `bazaarlink_test` database via `src/test/resources/application-test.properties`.

## Architecture, Security & Documentation
Located in `D:\ECOMMERCE_BAZZAARLINK_PROJECT\`:
- `Architecture/` — System Context, System Architecture, Domain/Module Boundaries, Deployment, and Database ER diagrams.
- `Documentation/` — `openapi.yaml`, `API_ENDPOINT_GUIDE.md`, `DATABASE_DESIGN.md`, `SECURITY_DESIGN.md`, `DATABASE_TECHNOLOGY_DECISION.docx`, `REQUIREMENT_TRACEABILITY_MATRIX.md`, `RELEASE_NOTES_AND_MAINTENANCE.md`, `ASSIGNMENT_REVISION_REQUIRED.docx`.
- `Testing/` — `TEST_EXECUTION_REPORT.md` (`TC-01`..`TC-59`), `SECURITY_TESTING_REPORT.md`.
- `Deployment/` — `DEPLOYMENT_AND_RECOVERY_GUIDE.md`, plus `sb-ecom/Dockerfile`, `render.yaml`, and `ecom-frontend/vercel.json`.
