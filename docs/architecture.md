# Architecture decisions

## ADR-001: Spring Boot owns financial business rules

The Java backend is the source of truth for balances, transaction state transitions, authorization and ledger writes. The frontend must not calculate or decide whether a transfer is valid.

## ADR-002: Next.js server-side tRPC bridge

The browser calls tRPC. A tRPC procedure on the Next.js server calls the Spring Boot REST API. This keeps the browser away from the backend service and avoids requiring browser-to-backend CORS for this topology.

## ADR-003: Ledger-first financial modelling

Transfers will be represented by balanced ledger entries. Balance changes and ledger writes must happen in one database transaction. We will design the exact schema and concurrency strategy together before implementing transfers.
