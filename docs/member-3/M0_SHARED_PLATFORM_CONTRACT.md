# M0 Shared Platform Contract

**Baseline:** remote develop at d87beeb8e5847d7f29b969a54272f658bda3fdee  
**Status:** PASS WITH LIMITATIONS  
**Purpose:** bind PM-KISAN to existing shared infrastructure without duplicating it or claiming missing services.

## 1. Integration boundary

PM-KISAN belongs inside the current Spring Boot application. The Maven coordinate is com.krishisaarthi:backend and the existing package root is com.krishisaarthi.backend. Candidate module root: com.krishisaarthi.backend.schemes.pmkisan. This is a proposed Member 3 package, not an existing package. No second Maven project, application entry point, user table, JWT implementation, response envelope, exception advice, or platform database is allowed.

Member 1 owns shared backend/platform facilities. Member 2/RAG owns the frontend and assistant/knowledge module. Member 3 owns PM-KISAN domain behavior and its additive module persistence after shared conventions are agreed. Latest develop includes Member 1's merged backend work; it does not include Member 2/RAG or PM-KISAN code.

## 2. Backend and package contract

- Use the existing Spring Boot application and its managed dependency versions. Do not change the POM or add dependencies for M0.
- Use the existing com.krishisaarthi.backend namespace. Keep scheme controllers/use cases/domain/rules/persistence inside a PM-KISAN module boundary; do not access JPA from controllers or make repositories decide eligibility.
- Reuse common exception and response types. Do not add another global controller advice.
- Place request validation on DTOs using Jakarta Bean Validation and @Valid, then enforce domain invariants inside PM-KISAN use cases.
- Put transactions around bounded local use cases; do not hold database transactions open over object-storage, land, bank, identity, NPCI, or portal calls.
- Keep source/payment/admin observations separate from substantive rule findings. Never let missing evidence become a negative outcome.

Existing convention evidence: backend/pom.xml; BackendApplication; docs/api-guidelines.md; common/api/ApiResponse; common/exception/ApiErrorResponse and GlobalExceptionHandler. Dependency injection is Spring constructor injection in the existing auth services and repositories.

## 3. Database and migration contract

### Current shared baseline

At develop d87beeb8e5847d7f29b969a54272f658bda3fdee, backend is configured for PostgreSQL through environment-backed datasource properties. docker-compose.yml declares pgvector/pgvector:pg17, a persisted volume and a PostgreSQL health check. The POM declares Spring Data JPA, Flyway, Flyway PostgreSQL support and the PostgreSQL runtime driver. Hibernate DDL mode is validate, JPA open-in-view is false, and Flyway is enabled at classpath:db/migration. Configured secrets and database URL values are intentionally not repeated.

Migrations currently present:

1. V1__enable_pgvector_extension.sql
2. V2__create_users_table.sql

The users migration uses UUID, TIMESTAMPTZ, unique/lower-case email and an enum-like role CHECK. The User entity uses Java UUID and Instant.

### Ownership and future PM-KISAN changes

- Member 1 owns the shared database engine/version, connection provisioning, environment secrets, database and migration baseline, common infrastructure tables, migration policy, DDL/runtime roles, schema/namespace, deployment, DB backups/restores, and test database.
- Member 3 owns the PM-KISAN table design and additive PM-KISAN migration contents only after Member 1 approves ownership, namespace, references, migration sequence, review and deployment conventions.
- Never edit or rename applied V1/V2 migrations. At M1 time, re-read develop and coordinate the next migration number; V3 is not reserved by this M0 document.
- Reuse the shared users table only for an authenticated platform actor reference if Member 1 approves the semantic and FK contract. User ID is not proof of PM-KISAN beneficiary identity or land ownership. Do not create duplicate user/person/role tables.
- Before a migration is accepted, test it against the agreed clean PostgreSQL version, existing migration chain, constraints, rollback/forward-fix policy and least-privilege runtime role.
- The Phase 3 proposal has 22 PM-KISAN-specific tables; none is present in develop. No PM-KISAN table or migration is created by M0.

**Current PostgreSQL service running:** NOT VERIFIED. **Migration execution against configured DB:** NOT VERIFIED. No DB process was started during M0.

## 4. Authentication and authorization contract

### Existing behavior

AuthController exposes POST /api/v1/auth/register and POST /api/v1/auth/login. AuthService normalizes email, hashes the password with BCrypt via shared SecurityConfig, and registration assigns FARMER. The JWT resource server is stateless. The HS256 token uses a Base64 secret with a minimum of 32 decoded bytes and validates issuer. Claims include UUID subject, email, role, issued-at, expiry, and JWT ID. The role converter maps role to ROLE_ authorities.

Current roles are FARMER, AGRICULTURE_EXPERT, ADMIN. SecurityConfig permits auth registration/login, Swagger, and health, limits /api/v1/admin/** to ADMIN and /api/v1/expert/** to AGRICULTURE_EXPERT or ADMIN, and requires authentication on all remaining paths.

### PM-KISAN authorization requirement

Authentication alone is not authorization to view or alter a case. Before PM-KISAN endpoints are implemented, Member 1 and Member 3 must define and test:

- How case owner/subject is linked to a shared user or opaque person reference, without equating the account holder automatically with scheme beneficiary.
- Tenant/State/jurisdiction scope and server-side resolution.
- Case owner, assisted operator, verifier, PM-KISAN reviewer, policy approver, platform admin and service-client actions.
- Assignment and reviewer authority boundaries, including whether an Agriculture Expert role is relevant. Do not infer this from its name.
- Case-level access on every list, read, evidence, assessment, review and audit operation.
- 401 and 403 behavior for filter-chain rejections, including whether responses follow ApiErrorResponse. Current code has no explicit AuthenticationEntryPoint or AccessDeniedHandler.

Do not duplicate User, password, JWT, role, or token services. Do not trust userId, role, reviewer, authority scope, case owner, or requested outcome fields from a client body. No PM-KISAN reviewer mapping is approved or implemented.

## 5. API integration contract

Use the existing /api/v1 version convention, ApiResponse<T> for successful responses, ApiErrorResponse for API errors, GlobalExceptionHandler for handled MVC errors, ResourceNotFoundException for missing domain resources, @Valid on request DTOs, and the documented 400/401/403/404/405/409/500 status meanings. OpenAPI is configured at /v3/api-docs and Swagger UI at /swagger-ui.html, subject to security configuration.

Provisional PM-KISAN prefix: /api/v1/pm-kisan. It is compatible with existing versioning but no PM-KISAN route exists. Do not add a second response wrapper or @ControllerAdvice.

Not established in current code or guidelines: request/correlation ID propagation; cursor/pagination standard; Idempotency-Key persistence/replay behavior; rate limit; common problem response for filter-chain 401/403; and exact timestamp/date DTO rules. Member 1 must confirm these before the corresponding endpoint is published. Member 3 supplies PM-KISAN DTO meanings and validation rules. Member 2 consumes the shared DTOs and displays substantive outcome separately from administrative/payment states.

API implementation acceptance: authenticated actor comes from SecurityContext; case scope is re-checked server-side; requests cannot set outcome/release/reviewer authority; all validation and domain errors follow the agreed common response; status history is typed by dimension; assessment responses pin as-of date/release/version and explanation without leaking protected identifiers or evidence bytes.

## 6. Evidence, privacy and document architecture

No file service, upload API, storage client, scanning/OCR, file metadata entity, quarantine, controlled download, evidence-access log, retention/deletion, or legal-hold capability was found in develop. The .env.example contains variable names only in this document; secret values are not recorded.

Before upload or protected content retrieval, Member 1 must specify the private provider, encryption and key owner, service identity, upload/download authorization, file size/type limits, scan/quarantine/fail-closed behavior, metadata/object version contract, access logging, retention/deletion/legal hold, incident process and backup/restore. Member 3 defines scheme evidence kinds and fact/verification semantics; the module may only reference an approved storage object. Do not use public URLs or an ad hoc local filesystem. Until approved service behavior is available, upload remains disabled. A manual reference workflow is possible only after Member 1 approves its privacy and access model.

Store only the minimum necessary PII. Do not store raw Aadhaar, PAN, passwords, bank account details, biometrics, tokens, signed URLs, or evidence bytes in PM-KISAN records, ordinary logs, or assessment explanations. Security acceptance includes case-scoped authorization of both metadata and bytes, not just private bucket configuration.

## 7. Audit, retention and operations

The shared branch has an Actuator dependency, a public health matcher, and a Docker database healthcheck. These are not a scheme audit ledger or production operations contract. No PM-KISAN audit event, append-only role, DDL/runtime privilege split, external immutable sink, audit review, access log, backup/restore evidence, retention schedule, incident process or monitoring alert was found.

Member 1 owns database privileges, platform audit destination, backup/restore, monitoring/alerting, incident response and retention/legal hold. Member 3 owns PM-KISAN action/event semantics and redaction-safe references. For assessments, persist assessment plus required audit event atomically. Protect historical evidence, rule releases and decisions from routine updates/deletes. Any hash chain is only tamper-evident and cannot prove complete capture or prevent privileged rewrite. Verify restore of assessment metadata and referenced retained evidence before production claims.

## 8. External integrations

No authorized State land, PM-KISAN portal, e-KYC, bank/CBS, NPCI, FTO/payment, or government evidence adapter is present. Require an approved source/provider contract, legal purpose, minimal fields, credentials, sandbox, timeout/retry/idempotency, provenance, access log and failure-state behavior before enabling an adapter. No scraping or undocumented endpoint is permitted. External failure or payment status must never become a substantive ineligibility rule.
