# FinFlow — Digital Banking & Payments Learning Project

A learning repository designed to simulate day-to-day work in a fintech engineering team.

## Stack

- Frontend: Next.js App Router, React, TypeScript, Tailwind CSS, shadcn/ui, Radix UI
- Data layer: tRPC, TanStack Query, Zod
- Forms and authentication: React Hook Form, Auth.js
- Backend: Java 21, Spring Boot, Spring Data JPA, Spring Security, Maven
- Database: PostgreSQL 16
- Local infrastructure: Docker Compose

## Architecture

The browser calls tRPC procedures hosted by Next.js. Those server-side procedures call the Spring Boot REST API. Spring Boot owns business rules and persistence.

Browser → Next.js UI → tRPC procedure → Spring Boot controller → service → repository → PostgreSQL

The browser must not call the Spring Boot service directly.

## Repository layout

- `frontend/` — Next.js application (created in Phase 1)
- `backend/` — Spring Boot application (starter included)
- `database/` — SQL scripts and database notes
- `docs/` — architecture decisions and API documentation

## Run PostgreSQL

```bash
docker compose up -d
docker compose ps
```

Connection details for local development:
- Host: `localhost`
- Port: `5432`
- Database: `finflow`
- Username: `finflow_app`
- Password: `local_dev_only_change_me`

These credentials are for a disposable local learning environment only. Never reuse them in production.

## Run the backend (Windows PowerShell)

```powershell
cd backend
$env:DB_URL="jdbc:postgresql://localhost:5432/finflow"
$env:DB_USERNAME="finflow_app"
$env:DB_PASSWORD="local_dev_only_change_me"
.\mvnw.cmd spring-boot:run
```

On macOS/Linux, use `./mvnw spring-boot:run`.

Health check: http://localhost:8080/api/health

## Learning roadmap

### Phase 0 — Repository and environment
- Understand the repository layout and request flow.
- Run PostgreSQL and the backend.
- Learn the Git workflow: branch, commit, push, pull request.

### Phase 1 — Frontend foundation
- Create the Next.js App Router application in `frontend/`.
- Add Tailwind and shadcn/ui.
- Build the dashboard shell and navigation.
- Add tRPC and TanStack Query.

### Phase 2 — Accounts
- Create account entity, repository, service, controller, DTOs and tests.
- Persist accounts in PostgreSQL.
- Fetch account summaries through tRPC.
- Build the account overview UI.

### Phase 3 — Transaction history
- Model transaction status and transaction records.
- Add filtering, pagination and sorting.
- Build the transaction table and detail view.

### Phase 4 — Money transfers
- Validate transfer requests.
- Implement atomic debit/credit and ledger entries.
- Add idempotency to prevent duplicate processing.
- Test insufficient funds, duplicate requests and concurrent transfers.

### Phase 5 — Beneficiaries and forms
- Add beneficiary management.
- Use React Hook Form and Zod.
- Add server-side validation and meaningful error responses.

### Phase 6 — Authentication and authorization
- Integrate Auth.js on the frontend.
- Secure backend APIs with Spring Security.
- Enforce ownership and role checks on the backend.

### Phase 7 — Production-quality engineering
- Add Flyway migrations.
- Add integration tests and API error handling.
- Add structured logging and audit events.
- Add CI checks and pull-request review practice.

## Important engineering rules

1. Never use floating-point types (`float`/`double`) for money. Use `BigDecimal` in Java and integer minor units or a decimal-safe representation in TypeScript.
2. A transfer must be atomic: either all ledger and balance effects commit, or none do.
3. Prevent duplicate transfer execution with an idempotency key.
4. Never trust a customer/account ID supplied by the browser without checking authorization.
5. Validate at both the API boundary and business-rule layer.
6. Do not store real credentials in Git.
7. Do not treat a successful HTTP response as proof that a financial operation is correct; verify persisted state and ledger consistency.

## Git workflow we'll practise

```bash
git switch -c feature/account-summary
# make a focused change
git status
git diff
git add .
git commit -m "feat(account): add account summary endpoint"
git push -u origin feature/account-summary
```

Open a pull request with:
- What changed?
- Why was it needed?
- How was it tested?
- Screenshots or API examples where useful
- Risks and follow-up work

## Scope and safety

This is a simulated learning system. It is not connected to banks, payment networks or real customer funds. Authentication, authorization and financial controls will be developed as learning exercises and must not be represented as production-ready without independent security review.
