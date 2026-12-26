# M0 Integration Decision Register

**Audit baseline:** remote develop at d87beeb8e5847d7f29b969a54272f658bda3fdee  
**Status:** PASS WITH LIMITATIONS  
**Rule:** a code fact is not automatically a team approval. Pending decisions stay pending until the owner records an accepted contract or test.

## 1. Confirmed repository facts

| ID | Decision/fact | Evidence at audited develop | Status | M0 consequence |
|---|---|---|---|---|
| C-01 | One backend application is the integration target. | backend/src/main/java/com/krishisaarthi/backend/BackendApplication.java is the sole application entry point in the tree. | PASS | PM-KISAN must be a module in this app; no second app. |
| C-02 | Maven coordinates and Java package are aligned. | backend/pom.xml declares group com.krishisaarthi; Java package root is com.krishisaarthi.backend. | PASS | Candidate PM-KISAN package may be nested below this root, subject to team naming approval. |
| C-03 | Backend version baseline. | POM parent Spring Boot 4.2.1; Java target 21; wrapper config Maven 3.10.2. | PASS | Do not change versions for M0. Local Java/Maven runtime and build success are NOT VERIFIED. |
| C-04 | Shared PostgreSQL/Flyway baseline exists in code. | docker-compose.yml uses pgvector/pgvector:pg17; application properties enable Flyway at classpath:db/migration; V1 and V2 exist. | PASS WITH LIMITATIONS | Treat PG17 and Flyway as configured target; actual DB is not verified running and migrations were not executed in M0. |
| C-05 | Shared account authentication is JWT bearer and stateless. | AuthController, AuthService, JwtConfiguration, TokenService, SecurityConfig and User entity in auth package. | PASS | Reuse shared identity; never add a second password/JWT implementation. |
| C-06 | Shared roles are FARMER, AGRICULTURE_EXPERT and ADMIN. | Role.java and SecurityConfig role matchers. | PASS | No PM-KISAN reviewer/approver role exists; do not map Agriculture Expert to it by inference. |
| C-07 | Common response and API rules exist. | docs/api-guidelines.md; ApiResponse, ApiErrorResponse, GlobalExceptionHandler; /api/v1 and OpenAPI configuration. | PASS | Follow existing types and conventions; do not create a competing envelope/advice. |
| C-08 | Flyway baseline is sequential V1/V2. | backend/src/main/resources/db/migration contains V1__enable_pgvector_extension.sql and V2__create_users_table.sql. | PASS | Never change applied files; coordinate next migration number from current develop at M1 time. |
| C-09 | Frontend is still a JavaScript/Vite starter. | frontend/src/App.jsx and main.jsx; no router or API client in develop. | PASS | No PM-KISAN frontend in M0; Member 2 owns direction and integration. |
| C-10 | Member 1 changes are integrated; RAG is separate. | Remote branch and PR state: Member 1 PRs #1–#4 merged to develop; feature/rag-module remains separate. | PASS | Do not merge or change Member 2/RAG branch. |
| C-11 | Phase 2/3 PM-KISAN documents are not in latest develop. | Remote develop tree has docs/api-guidelines.md but no PM-KISAN research/design tree. | PASS | M0 cannot claim source traceability artifacts are in the shared branch; arrange a separate approved documentation handoff before executable rules. |
| C-12 | GitHub access channel. | gh CLI unavailable; GitHub integration can read repo and reports push permission. Local fetch failed because .git/FETCH_HEAD is not writable. | PASS WITH LIMITATIONS | Use the connected integration for the authorized Member 3 branch/PR; local checkout remains main and must not be treated as synced develop. |

## 2. Pending team decisions and gates

| ID | Decision required | Owner | Status | Recommended resolution and acceptance evidence |
|---|---|---|---|---|
| P-01 | Confirm exact PM-KISAN package root and module package conventions under com.krishisaarthi.backend. | Member 1 + Member 3 | NOT VERIFIED | Approve package root and simple subpackage structure in M1 plan; compile check demonstrates component scan includes it. |
| P-02 | Confirm how a PM-KISAN case subject/beneficiary relates to the shared User UUID or any person/profile identifier. | Member 1 + Member 3; product/policy owner if scheme identity meaning is involved | NOT VERIFIED | Document separate actor/account and scheme-beneficiary concepts, FK/reference choice and authorized scope. Add cross-account denial tests. |
| P-03 | Define case, tenant, State and jurisdiction scope enforcement and permitted actions. | Member 1 provides common primitive; Member 3 supplies scheme action matrix | NOT VERIFIED | Test applicant/owner, operator, verifier, reviewer, approver, admin and service access, including cross-case and cross-State denial. |
| P-04 | Decide whether any existing role is authorized for PM-KISAN review and identify policy approver authority. | Member 1 + Member 3; qualified policy authority | NOT VERIFIED | Named authority/role scope, assignment and decision rules recorded; never infer from role name. |
| P-05 | Confirm filter-level 401/403 error envelope and common request/correlation ID. | Member 1 | NOT VERIFIED | Integration tests prove missing/invalid token and forbidden case return documented common responses without leaking existence. |
| P-06 | Confirm pagination/cursor, idempotency, rate limit and date/instant rules for PM-KISAN operations. | Member 1 + Member 3; Member 2 for client consumption | NOT VERIFIED | Add common contract examples and replay/concurrency tests before endpoint publication. |
| P-07 | Approve PM-KISAN schema namespace, FK to platform identities, table naming and migration-review/deployment convention. | Member 1 + Member 3 | NOT VERIFIED | Review an additive PM-KISAN migration against existing V1/V2 on clean PG17; preserve all applied versions. |
| P-08 | Approve private evidence storage, scanning/quarantine, metadata/object-version interface and secure download. | Member 1 | NOT IMPLEMENTED | Do not enable uploads until provider, failure behavior, case-scope tests, access logging and retention are accepted. |
| P-09 | Define evidence/access retention, deletion/legal hold, audit event destination, DB runtime/DDL permissions, backup/restore and monitoring. | Member 1; Member 3 defines scheme event meaning | NOT IMPLEMENTED | Produce platform runbook and prove atomic assessment/audit, protected history permissions, access logs and restore reconciliation. |
| P-10 | Confirm how to make approved PM-KISAN research available on the shared branch. | Member 3; team reviewer | NOT VERIFIED | Review untracked local research for source integrity and permission, then make a separately scoped source-document PR or provide an accepted shared location. No research files are added by this M0 PR. |
| P-11 | Confirm frontend route, API client, auth token handling and explanation/status presentation. | Member 2 | NOT VERIFIED | Agree route and DTO/error examples; show five eligibility outcomes and independent admin/payment/e-KYC states; test authenticated calls. |
| P-12 | Establish reproducible build/test and CI commands for the latest develop baseline. | Member 1 for backend/CI; Member 2 frontend; Member 3 module tests | NOT VERIFIED | Run backend context test and frontend build/lint in an approved environment; add CI ownership/evidence. M0 installed nothing and ran no builds. |

## 3. Implemented decisions versus design proposals

Implemented at the audited commit: project/package alignment, Spring Boot/JWT security baseline, User and Role, PostgreSQL/pgvector configuration, Flyway V1/V2, common response/error handling, /api/v1 guidelines, validation, CORS, OpenAPI and a minimal backend context test.

Not implemented: PM-KISAN modules/tables/endpoints/rules, case/farmer identity and scope, PM-KISAN reviewer/approver authorities, PM-KISAN evidence storage, file scanning, scheme audit, retention, backup/restore, operational monitoring, and frontend integration.

Design-only or pending: the prior local Phase 3 PM-KISAN proposals and 22-table schema are not in latest develop; use them only after they are reviewed and available on the shared branch. The GitHub user-supplied approval of architecture boundaries does not approve unlisted technical details.

## 4. M1 decision

**M1 is not authorized by this M0 prompt.** Technically, package, database/Flyway, JWT, and common API foundations now exist, so a narrowly scoped PM-KISAN domain foundation can be planned. Rule modelling is blocked until the approved Phase 2/3 source baseline is made available to reviewers. Persistence endpoints require tested case-level authorization and database integration. Evidence upload and production auditability remain separately blocked.

The M0 branch/PR must not implement any of those M1 items.
