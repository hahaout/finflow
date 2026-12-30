# FinFlow --- Lessons 1--40 Revision Guide

A revision guide for the educational FinFlow digital-banking backend
project.

> **Project scope:** FinFlow is a learning and interview-preparation
> project. It is not connected to real banking/payment networks and is
> not production-ready merely because the lessons are complete.

## Technology stack and architecture

-   **Backend:** Java 21, Spring Boot 3.5.x, Spring Data JPA, Spring
    Security 6
-   **Database:** PostgreSQL
-   **Testing:** JUnit 5, Spring Boot Test, Testcontainers
-   **Deployment learning:** Docker and Docker Compose
-   **Planned frontend:** Next.js, TypeScript, tRPC, React Query, Zod,
    Auth.js

Target request flow:

``` text
Browser
  |
  v
Next.js frontend
  |
  v
tRPC server-side bridge
  |
  v
Spring Boot REST API
  |
  v
Controller -> Service -> Repository/JPA
  |
  v
PostgreSQL
```

The browser should call the Next.js application, not the Spring Boot API
directly.

------------------------------------------------------------------------

# Part I --- Foundations and Spring Boot

## Lesson 1 --- Development environment and Git foundations

### What to know

-   Install and verify the Java Development Kit, Maven, Git, an IDE, and
    PostgreSQL.
-   Understand the difference between a JDK, JVM, and build tool.
-   Maven manages dependencies, compiles code, runs tests, and packages
    the application.
-   Git tracks source-code history. A commit is a recorded change; a
    branch supports isolated work.
-   Keep secrets, generated files, and local configuration out of source
    control.

### Useful commands

``` powershell
java -version
mvn -version
git --version
git status
git add .
git commit -m "Describe the change"
```

### Revision point

A successful compilation does not prove that the application works
correctly. Tests and runtime checks are also necessary.

## Lesson 2 --- Spring Boot structure and HTTP request flow

### What to know

-   Spring Boot starts and configures the application.
-   A controller receives HTTP requests.
-   A service contains business logic.
-   A repository accesses persisted data.
-   Dependency injection lets Spring provide required objects.

Typical request flow:

``` text
HTTP request -> Controller -> Service -> Repository -> Database
HTTP response <- Controller <- Service <-
```

### Revision point

Keep controllers thin. Do not put database queries or complex financial
rules directly in controller methods.

## Lesson 3 --- Controller, Service, Repository, and dependency injection

### What to know

-   `@RestController` defines HTTP endpoints.
-   `@RequestMapping`, `@GetMapping`, and `@PostMapping` map routes.
-   `@Service` marks business-logic components.
-   `JpaRepository` provides common persistence methods.
-   Prefer constructor injection over field injection.
-   DTOs separate the external API contract from database entities.

### Example repository

``` java
public interface CustomerRepository
        extends JpaRepository<Customer, Long> {
    Optional<Customer> findByEmail(String email);
    boolean existsByEmail(String email);
}
```

### Revision point

Do not return entities blindly from public APIs. Use request and
response DTOs to control exposed fields.

## Lesson 4 --- HTTP status codes and exception handling

### Important status codes

  -----------------------------------------------------------------------
  Status                              Meaning
  ----------------------------------- -----------------------------------
  200                                 Request succeeded

  201                                 Resource created

  400                                 Invalid request

  401                                 Authentication required or failed

  403                                 Authenticated but not permitted, or
                                      request blocked by a security
                                      control

  404                                 Resource not found

  409                                 Conflict with current state or
                                      business rule

  500                                 Unexpected server error
  -----------------------------------------------------------------------

### What to know

-   Use `@RestControllerAdvice` and `@ExceptionHandler` for consistent
    error responses.
-   Validate incoming DTOs with Jakarta Bean Validation, for example
    `@NotBlank`, `@Email`, and `@Valid`.
-   Do not expose stack traces, SQL details, secrets, or internal
    exception messages to clients.
-   Database unique constraints should enforce uniqueness even if the
    application checks first.

## Lesson 5 --- Database transactions and `@Transactional`

### ACID

-   **Atomicity:** all participating changes commit, or none do.
-   **Consistency:** constraints and business invariants remain valid.
-   **Isolation:** concurrent transactions are isolated according to the
    configured level.
-   **Durability:** committed data survives failures within the
    database's durability guarantees.

### What to know

-   `@Transactional` normally rolls back on unchecked exceptions and
    `Error`, not every checked exception by default.
-   Put a transaction around the complete business operation, not just
    one repository call.
-   Financial amounts should use `BigDecimal`, not `double` or `float`.
-   Use `compareTo()` to compare `BigDecimal` numerical values when
    scale should not matter.

### Revision point

`@Transactional` provides atomicity for participating database
operations. It does **not** by itself prevent concurrent spending or
duplicate requests.

## Lesson 6 --- Concurrency and account locking

### The race condition

Two requests can read the same balance before either updates it. Both
may decide that sufficient funds are available.

### Optimistic locking

``` java
@Version
private Long version;
```

JPA/Hibernate uses the version to detect stale updates. A conflicting
transaction may fail with an optimistic-locking exception.

### Pessimistic locking

``` java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select a from Account a where a.id = :id")
Optional<Account> findByIdForUpdate(@Param("id") Long id);
```

The database locks the row so competing writers must wait.

### Revision points

-   Locking and balance validation must be part of the same transaction.
-   Lock multiple accounts in a consistent order, such as ascending
    account ID, to reduce deadlocks.
-   Optimistic locking detects conflicts; it does not prevent two
    requests from initially reading the same version.

------------------------------------------------------------------------

# Part II --- Ledger, Idempotency, and Reliability

## Lesson 7 --- Double-entry bookkeeping

### Core rule

Every financial transaction has balanced debit and credit entries:

``` text
Total debits = Total credits
```

Example: Alice sends Bob €100.

``` text
Debit  Alice account   €100
Credit Bob account     €100
```

### What to know

-   A ledger transaction groups the entries belonging to one financial
    event.
-   A ledger entry records the account, amount, and debit/credit
    direction.
-   The ledger should be append-only.
-   Correct committed entries using reversal transactions, not by
    silently editing or deleting history.

### Important limitation

A globally balanced ledger does not prove that every individual
transaction is balanced. Reconciliation should check each transaction
and currency as appropriate.

## Lesson 8 --- Integrating the ledger with TransferService

### Typical transfer flow

1.  Validate the request.
2.  Load and validate the sender and receiver.
3.  Check account status and available funds.
4.  Debit the sender and credit the receiver.
5.  Record the corresponding ledger transaction and entries.
6.  Save the transfer record.
7.  Commit all participating changes together.

### Revision points

-   The account changes, transfer record, and ledger entries should
    participate in the same database transaction.
-   Avoid `REQUIRES_NEW` for the core ledger write if it must roll back
    with the transfer.
-   A teaching implementation is not automatically a production-grade
    accounting ledger.

## Lesson 9 --- Idempotency concepts

### The problem

A client sends a transfer request, the server processes it, but the
response is lost. The client retries. Without idempotency, the same
logical payment could execute twice.

### The solution

-   Client creates one idempotency key per logical operation.
-   Retries of that operation reuse the same key.
-   A genuinely new operation gets a new key.
-   Store a request fingerprint and the original result.
-   Same key + same request: return the original result.
-   Same key + different request: reject with a conflict.
-   Enforce key uniqueness in the database.

### Revision point

An idempotency key is not a substitute for account-level concurrency
control.

## Lesson 10 --- Initial idempotency implementation

### Typical record

An idempotency record may contain: - Idempotency key - Request
hash/fingerprint - Transfer ID or stored response - Creation timestamp -
Customer or merchant scope, where appropriate

### Request fingerprint

Hash the significant request fields, such as sender account ID, receiver
ID, and normalized amount.

Normalize decimal amounts before hashing. For example, `100.0` and
`100.00` should represent the same amount if the business contract
treats them as equivalent.

### Revision points

-   Same key and different payload must not silently return an unrelated
    result.
-   Store the original result so retries can receive the same outcome.
-   The idempotency record and financial operation should share a
    transaction.

## Lesson 11 --- PostgreSQL concurrent idempotency reservation

### Why check-then-insert is unsafe

Two transactions can both query for a key, both see no row, and both
attempt to insert it.

### PostgreSQL pattern

``` sql
INSERT INTO idempotency_records (
    idempotency_key,
    request_hash,
    created_at
)
VALUES (
    :key,
    :hash,
    CURRENT_TIMESTAMP
)
ON CONFLICT (idempotency_key) DO NOTHING;
```

The affected-row count indicates whether this request reserved the
key: - `1`: inserted/reserved by this transaction. - `0`: a conflicting
key already exists.

### Revision points

-   Add a real unique constraint on the idempotency key.
-   After a conflict, load the existing record and compare its request
    hash.
-   Do not insert the same record a second time after the native insert
    succeeded.
-   Keep reservation, transfer, ledger, and account updates in the same
    transaction.
-   A key should normally be scoped to the authenticated customer or
    merchant.

## Lesson 12 --- Testing idempotency and negative cases

Test at least: 1. New key executes the transfer. 2. Same key and same
payload returns the original result. 3. Same key and different payload
is rejected. 4. Concurrent requests with the same key execute only once.
5. Insufficient funds leaves financial state unchanged. 6. Invalid
amounts are rejected. 7. A failed operation does not leave a committed
reservation if reservation is meant to roll back with the transfer.

### Test quality

-   Assert database state, not only response equality.
-   Verify balances and ledger effects.
-   Use unique emails and idempotency keys to avoid test-data
    collisions.
-   Concurrency tests need independent transactions; an outer test
    transaction can distort the behavior being tested.

## Lesson 13 --- PostgreSQL integration tests with Testcontainers

### What to know

Testcontainers starts a real disposable PostgreSQL container for tests,
rather than relying on an in-memory database with potentially different
behavior.

Typical setup: - Add Testcontainers PostgreSQL and JUnit Jupiter test
dependencies. - Use `@Testcontainers`. - Declare a PostgreSQL
container. - Use `@DynamicPropertySource` to supply datasource URL,
username, and password to Spring.

### Revision points

-   Docker must be running.
-   Keep Testcontainers dependency versions aligned, preferably through
    the Testcontainers BOM.
-   Verify that every test class that starts a Spring context has a
    valid datasource configuration.
-   A passing build only proves the tests that actually ran.

## Lesson 14 --- Testing rollback behavior

### What to verify

When a transfer fails, verify that: - Sender balance is unchanged. -
Receiver balance is unchanged. - No transfer record is committed. - No
ledger entries are committed. - The idempotency reservation rolls back
if it is in the same transaction.

### Important nuance

A failure that happens before the ledger write does not prove that
ledger writes roll back. To test that, cause a controlled failure after
the ledger has been written but before commit.

## Lesson 15 --- Concurrent transfer testing

### Goal

If an account has €100 and two different requests each try to spend €80,
no more than €100 may be spent.

### Test design

-   Use two worker threads.
-   Coordinate their start with a `CountDownLatch`.
-   Give each request a different idempotency key.
-   Ensure each service invocation gets an independent transaction.
-   Collect both results and exceptions.
-   Reload database state after both operations finish.

### Expected invariant

Exactly one €80 transfer can succeed, leaving €20, assuming no other
activity and the operation rules described.

## Lesson 16 --- Pessimistic locking

### What to know

-   `PESSIMISTIC_WRITE` requests a database write lock.
-   Competing transactions must wait for the lock to be released.
-   Lock and validate all relevant accounts within the same transaction.
-   Acquire multiple locks in a consistent order to reduce deadlocks.

### Trade-off

Pessimistic locking can reduce certain race conditions but increases
waiting and lock contention. It is not automatically the best choice for
every workload.

## Lesson 17 --- Deadlocks and transaction isolation

### Deadlocks

A deadlock can occur when transactions hold locks that the other
transactions need.

Example: - Transaction A locks account 1 and waits for account 2. -
Transaction B locks account 2 and waits for account 1.

The database detects the cycle and aborts one transaction.

### Isolation levels

-   `READ COMMITTED`: PostgreSQL default; each statement sees committed
    data as of that statement.
-   `REPEATABLE READ`: provides a stable transaction snapshot, with
    serialization failures possible in some cases.
-   `SERIALIZABLE`: strongest standard isolation level; transactions may
    need retry after serialization failures.

### Revision point

Isolation level, row locks, constraints, and application validation
solve related but different problems.

## Lesson 18 --- Safe transaction retries

### What to know

-   Retry only errors that are transient and safe to retry.
-   A retry must execute in a fresh transaction.
-   Reload current database state and revalidate business rules.
-   Reuse the same idempotency key for the same logical operation.
-   Bound retries and use backoff; do not retry indefinitely.

Useful PostgreSQL SQLSTATE values: - `40P01`: deadlock detected. -
`40001`: serialization failure. - `23505`: unique violation ---
generally a business/concurrency condition to handle, not blindly retry.

### Architecture point

A retry coordinator should call a separately proxied transactional
service so each attempt gets a new transaction. Be careful with Spring
self-invocation, which can bypass proxy-based transaction behavior.

------------------------------------------------------------------------

# Part III --- Authentication and Authorization

## Lesson 19 --- Authentication versus authorization

-   **Authentication:** Who are you?
-   **Authorization:** What are you allowed to do?

Examples: - Logging in with email and password is authentication. -
Checking whether a user has permission to access an admin endpoint is
authorization. - A `401` generally means authentication is missing or
invalid. - A `403` means access is forbidden, or a security control such
as CSRF rejected the request.

## Lesson 20 --- User identity and account ownership

### What to know

-   Use one consistent identity model. In this project, `Customer` is
    the established identity entity.
-   An account belongs to a customer.
-   A customer ID supplied by the browser must not be trusted as proof
    of identity.
-   Obtain the authenticated customer ID from the security context/JWT.
-   Query accounts by both account ID and customer ID.

Example repository method when `Account` has a `Customer customer`
relation:

``` java
Optional<Account> findByIdAndCustomerId(
    Long accountId,
    Long customerId
);
```

### Revision point

Object identity and account ownership are separate. A customer can own
multiple accounts.

## Lesson 21 --- Password hashing with BCrypt

### What to know

-   Never store plaintext passwords.
-   Use Spring Security's `PasswordEncoder`.
-   BCrypt is a password-hashing algorithm with a configurable work
    factor.
-   Encode passwords at registration.
-   Verify login passwords using `matches(rawPassword, storedHash)`.

Example:

``` java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
}
```

### Revision point

Do not hash the incoming password manually and compare hashes. BCrypt
uses a salt; use `matches()`.

## Lesson 22 --- Database-backed `UserDetailsService`

### What to know

-   `UserDetailsService` loads a user by username, which in this project
    is the customer email.
-   `CustomUserDetailsService` retrieves the customer from
    `CustomerRepository`.
-   Map the stored password hash and authorities into Spring Security's
    `UserDetails`.
-   Configure a `DaoAuthenticationProvider` with the custom service and
    password encoder.
-   Assign roles on the server; never accept a role from a public
    registration request.

## Lesson 23 --- JWT authentication architecture

### What to know

-   A JWT access token carries signed claims.
-   The resource server validates the token signature and relevant
    claims.
-   Use a strong random signing secret for HMAC algorithms, or an
    appropriate asymmetric key arrangement.
-   Keep signing secrets outside source control.
-   Validate expiration and other relevant claims.
-   A token is not encrypted merely because it is encoded as a JWT.

### Revision point

Anyone holding a bearer access token may be able to use it until it
expires or is otherwise rejected. Protect it accordingly.

## Lesson 24 --- Login endpoint and access-token issuance

### Typical login flow

1.  Client submits email and password.
2.  `AuthenticationManager` authenticates credentials.
3.  `UserDetailsService` loads the customer.
4.  Password encoder verifies the password.
5.  `JwtService` creates an access token.
6.  API returns the token and its expiry information.

### Revision points

-   Public login endpoint must be permitted by the security
    configuration.
-   Registration must store a BCrypt hash.
-   Existing test or development customers with plaintext passwords will
    not authenticate using BCrypt.
-   Never log passwords or tokens.

## Lesson 25 --- JWT authorization and current customer identity

### What to know

-   Extract the authenticated identity from Spring Security's
    `SecurityContext`.
-   If the JWT contains a custom `role` claim, configure a JWT
    authentication converter to map it to Spring authorities.
-   Spring's default scope mapping does not automatically interpret
    every custom role claim.
-   Use the authenticated customer's ID for ownership checks.

### Revision point

Do not accept a customer ID in a request body as the authority for who
is performing a financial operation.

## Lesson 26 --- Securing transfers with JWT

### Correct identity model

-   The authenticated customer ID comes from the JWT.
-   The sender account ID identifies which of the customer's accounts
    will be debited.
-   The backend verifies that the sender account belongs to the
    authenticated customer.
-   The receiver account must also satisfy the application's transfer
    rules.
-   Store the actual account IDs in the transfer record.

### Revision point

Removing an untrusted `customerId` from a request does not mean removing
`senderAccountId`. They represent different things.

## Lesson 27 --- Secure transfer endpoints

A transfer request can include: - `senderAccountId` -
`receiverAccountId` - `amount` - Idempotency key, often in a request
header

The controller should obtain the authenticated customer ID from the
security context and pass it to the service.

The service must: - Verify sender ownership. - Check receiver validity
and transfer eligibility. - Validate amount and limits. - Apply
concurrency protection. - Record transfer and ledger changes atomically.

## Lesson 28 --- Role-based access control (RBAC)

Example roles: - `ROLE_USER` - `ROLE_ADMIN` - `ROLE_AUDITOR`

### What to know

-   Configure endpoint authorization rules in a deliberate order.
-   More specific matchers must appear before the catch-all rule.
-   `.anyRequest().authenticated()` should be last.
-   Enable method security if using annotations such as `@PreAuthorize`.
-   A user authenticated successfully can still receive `403` when they
    lack the required authority.

### Revision point

Authentication does not automatically grant administrative access.

## Lesson 29 --- Refresh-token design

### Access token versus refresh token

  Access token                    Refresh token
  ------------------------------- -----------------------------------
  Short-lived                     Longer-lived
  Sent to access protected APIs   Used to obtain a new access token
  Usually a signed JWT            Usually an opaque random value
  Expiration limits exposure      Must be stored and revocable

### Secure storage

-   Generate a high-entropy random refresh token.
-   Store only a cryptographic hash in the database.
-   Store expiry and revocation metadata.
-   Return the raw token only to the client.
-   Consider secure, HttpOnly, SameSite cookies and the associated CSRF
    design.

## Lesson 30 --- Refresh-token rotation

### Rotation flow

1.  Client submits the current refresh token.
2.  Server hashes it and finds the stored record.
3.  Server checks expiry and revocation.
4.  Server revokes the old token.
5.  Server generates and stores a replacement token hash.
6.  Server returns a new access token and the new raw refresh token.

### Critical issues

-   The replacement raw token must actually be returned; generating it
    and discarding it breaks the flow.
-   Concurrent refresh requests must not both successfully rotate the
    same token.
-   Use a row lock or an atomic conditional update to ensure only one
    request can consume a token.
-   Consider refresh-token family revocation and security logging when a
    revoked token is replayed.
-   Never log raw refresh tokens.

------------------------------------------------------------------------

# Part IV --- Banking Controls and Financial Operations

## Lesson 31 --- Account lifecycle management

Example account states: - `ACTIVE` - `FROZEN` - `CLOSED` - `SUSPENDED`

### What to know

-   Only eligible accounts should send or receive transfers.
-   A frozen account should not be treated as active.
-   Closing an account should follow explicit business rules, such as
    requiring a zero balance and no pending operations.
-   Persist enums as strings using `@Enumerated(EnumType.STRING)`.

Example migration for an existing PostgreSQL table:

``` sql
ALTER TABLE accounts
ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';
```

### Revision point

A Java field default and a database column default are different things.
Existing databases need a migration.

## Lesson 32 --- Transaction limits and fraud controls

### What to know

-   Validate that amounts are positive.
-   Apply per-transfer limits.
-   Consider daily, monthly, customer, account, and risk-based limits.
-   Validate limits before making financial changes.
-   A simple `SUM(transfers)` followed by a check may be unsafe under
    concurrent requests.

### Production consideration

Daily limits need concurrency-safe enforcement, such as a properly
locked limit/counter record or another atomic database design.

## Lesson 33 --- Audit logging

### Ledger versus audit log

  Ledger                        Audit log
  ----------------------------- ------------------------------------
  Records financial movements   Records actions and accountability
  Debit and credit entries      Actor, action, time, outcome
  Financial source of truth     Operational/security history

### What to know

-   Successful transfer audit events can participate in the same
    transaction as the transfer and ledger.
-   A failure audit may need `REQUIRES_NEW` so it can commit even when
    the transfer transaction rolls back.
-   `REQUIRES_NEW` works through a Spring-managed proxy; self-invocation
    can bypass it.
-   Avoid recording passwords, JWTs, raw refresh tokens, or unnecessary
    sensitive data.
-   Audit data needs access controls, retention, and tamper-resistance
    considerations.

### Important nuance

A `REQUIRES_NEW` audit write can itself fail. Decide how the system
handles audit-store unavailability and alert on failures; do not assume
the audit record is guaranteed under every outage.

## Lesson 34 --- Financial reconciliation

### Basic invariant

Total debit entries should equal total credit entries for the relevant
accounting scope.

A basic repository query can sum entries by type:

``` java
@Query("""
    SELECT COALESCE(SUM(e.amount), 0)
    FROM LedgerEntry e
    WHERE e.type = :type
""")
BigDecimal getTotalByType(
    @Param("type") LedgerEntryType type
);
```

### What to know

-   Use `BigDecimal` for monetary totals.
-   Compare numeric values with `compareTo()`.
-   Reconcile per ledger transaction, currency, and relevant account
    rules.
-   A global debit/credit equality check can hide offsetting errors.
-   Reconciliation detects discrepancies; it does not itself repair
    them.

------------------------------------------------------------------------

# Part V --- Testing and Production Readiness

## Lesson 35 --- Integration testing

### Test levels

  Test               Scope
  ------------------ -------------------------------------------
  Unit test          One class, often with dependencies mocked
  Integration test   Several components working together
  End-to-end test    Full user-visible request flow

### What to know

-   `MockMvc` can exercise Spring MVC endpoints without starting a real
    web server.
-   Test HTTP status codes, response bodies, validation, authentication,
    and authorization.
-   A service test passing does not prove the HTTP endpoint, filters,
    serialization, or security configuration works.
-   An unauthenticated request may be rejected with `401`; an
    authenticated but unauthorized request may receive `403`.
-   CSRF can also cause request rejection depending on security
    configuration.

## Lesson 36 --- Financial rollback testing

### What to verify

When a transfer fails after some participating writes: - Account updates
roll back. - Transfer record rolls back. - Ledger entries roll back. -
Idempotency reservation rolls back if it shares the transaction. -
Independently committed audit records may remain, by design.

### Rollback versus compensation

-   **Rollback:** undo uncommitted changes within a transaction.
-   **Compensation:** create a new corrective business operation after
    an earlier operation committed.

For a committed ledger transaction, use a reversal rather than deleting
historical entries.

## Lesson 37 --- Testing concurrent transfers

### What to test

Given an account balance of €100: - Two different requests each attempt
to transfer €80. - Both use different idempotency keys. - Exactly one
should succeed if the operations overlap and no other funds are
available. - The final sender balance should be €20. - Ledger debits and
credits should reflect only the successful transfer.

### Test design

-   Use separate threads and independent transactions.
-   Coordinate the start with `CountDownLatch`.
-   Do not wrap the entire concurrency test in one outer
    `@Transactional` transaction.
-   Collect results and exceptions from both futures.
-   Always shut down the executor.
-   Reload entities from the database before asserting final state.

## Lesson 38 --- Production configuration and secret management

### Environment variables

Use placeholders rather than committing credentials:

``` properties
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}

finflow.jwt.secret=${JWT_SECRET}

spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
```

### Profiles

-   `application-dev.properties`: development-only settings.
-   `application-test.properties`: test datasource and test settings.
-   `application-prod.properties`: production-specific non-secret
    settings.

### Production rules

-   Keep passwords and signing keys in a secrets manager or protected
    deployment environment.
-   Use strong, randomly generated secrets.
-   Use database migrations such as Flyway or Liquibase.
-   Use least-privilege database credentials.
-   Require HTTPS in production.
-   Do not expose SQL logs or secrets.

### JDBC troubleshooting

An error such as:

``` text
Unable to determine Dialect without JDBC metadata
```

often means Hibernate cannot connect to the configured database or
cannot obtain JDBC metadata.

Check: 1. Is the datasource URL configured? 2. Are username and password
present? 3. Is PostgreSQL running and reachable? 4. Is the PostgreSQL
JDBC driver present? 5. Does the test class load the intended test
datasource configuration?

Setting the dialect manually may hide dialect detection, but it does not
repair a missing database connection.

## Lesson 39 --- Dockerizing FinFlow

### Dockerfile example

Adjust the JAR filename to match the artifact Maven actually creates:

``` dockerfile
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY target/finflow-backend-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Docker Compose concepts

-   Run the backend and PostgreSQL as separate services.
-   Use a persistent volume for PostgreSQL data.
-   Pass credentials through protected environment variables or secrets.
-   Use the Compose service name as the database hostname from another
    container.
-   In the backend container, `localhost` means the backend container
    itself, not the PostgreSQL container.
-   `depends_on` alone does not guarantee database readiness; use health
    checks and a readiness strategy.

### Useful commands

``` powershell
docker build -t finflow-backend:1.0 .
docker compose up --build
docker compose ps
docker compose logs -f backend
docker compose down
```

Warning: `docker compose down -v` removes the Compose volumes and can
delete local database data.

## Lesson 40 --- Architecture review and interview preparation

### Be able to explain

1.  Why the project separates controller, service, and repository
    layers.
2.  How `@Transactional` protects a transfer from partial commits.
3.  Why locking is needed in addition to transactions.
4.  How double-entry bookkeeping works.
5.  How idempotency prevents duplicate logical requests.
6.  How JWT authentication differs from authorization.
7.  How account ownership is enforced.
8.  Why refresh tokens should be hashed and rotated.
9.  Why audit logs and ledgers are different.
10. How integration and concurrency tests validate financial invariants.

### Do not overstate project maturity

A project is not production-ready just because it has JWT, Docker,
tests, and a ledger. Production readiness also requires threat
modelling, security review, operational controls, backups, monitoring,
migrations, incident response, and appropriate financial/compliance
review.

------------------------------------------------------------------------

# FinFlow revision cheat sheet

  -----------------------------------------------------------------------
  Concept                             Remember
  ----------------------------------- -----------------------------------
  Controller                          Handles HTTP input/output

  Service                             Implements business rules

  Repository                          Persists and retrieves data

  DTO                                 Defines API input/output shape

  `@Transactional`                    Atomicity across participating
                                      operations

  `@Version`                          Detects stale concurrent updates

  Pessimistic lock                    Makes competing writers wait

  Double-entry ledger                 Debits equal credits within the
                                      relevant scope

  Idempotency                         Same logical request does not
                                      execute twice

  BCrypt                              Password hashing

  JWT                                 Signed claims used for
                                      authentication/authorization

  Refresh token                       Longer-lived credential used to
                                      obtain new access tokens

  RBAC                                Authorization based on
                                      roles/authorities

  Audit log                           Records who did what and when

  Reconciliation                      Checks financial records for
                                      discrepancies

  Testcontainers                      Runs integration tests against real
                                      service containers

  Flyway/Liquibase                    Database schema migration tools

  Docker Compose                      Runs multiple services together
  -----------------------------------------------------------------------

# Suggested final revision sequence

1.  Explain the architecture without looking at this guide.
2.  Trace one transfer from HTTP request to database commit.
3.  Explain how the system prevents duplicate requests.
4.  Explain how it prevents concurrent overspending.
5.  Explain what rolls back when a transfer fails.
6.  Explain how a committed transfer is reversed.
7.  Run the full Maven test suite against the intended test database.
8.  Build and run the Docker Compose environment.
9.  Review security, migrations, backups, and monitoring.
10. Practise explaining the design decisions in an interview.

## Project status reminder

The JDBC metadata failure previously encountered in
`FinFlowApplicationTests` remains an unresolved issue in the project
history. Resolve it and run the complete test suite before treating the
test setup as verified.

------------------------------------------------------------------------

**End of Lessons 1--40.**

Use this guide as a revision reference, but verify each implementation
in the codebase. A concept being covered in a lesson does not prove that
its code or tests are complete.
