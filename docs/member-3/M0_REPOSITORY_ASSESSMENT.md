# M0 Repository Assessment

**Project:** KrishiSarthi  
**Owner:** Member 3 — PM-KISAN scheme module  
**Audit basis:** latest remote develop observed at d87beeb8e5847d7f29b969a54272f658bda3fdee  
**Audit date:** 2026-12-26 UTC  
**Status:** PASS WITH LIMITATIONS

This is an evidence-based assessment of the shared repository baseline. It separates implemented code from design intent and from decisions that still need an owner. No backend, frontend, configuration, migration, research report, or unrelated local file was changed for this assessment.

## 1. Repository synchronization and access

The configured repository is https://github.com/atharva9282/krishiSarthi.git. Git is available locally (2.55.0.windows.3). The GitHub CLI is not installed, so gh --version is unavailable and gh auth status could not be run. The connected GitHub repository integration can read the public repository and reports pull and push permission.

The local workspace is an older checkout on main at 4f86fe4f07a970835d4baa1461c6c0e68450eb23. Its initial status had pre-existing untracked .vscode/, PM-KISAN-Research-Source/, and docs/. A local git fetch origin --prune --tags was attempted and failed with “cannot open .git/FETCH_HEAD: Permission denied”; local develop checkout/pull was therefore not possible. No tracked local content was changed. Remote branch and file state was read through the GitHub integration instead.

At audit time, the remote branches were:

| Remote branch | Head | Finding |
|---|---|---|
| develop | d87beeb8e5847d7f29b969a54272f658bda3fdee | Current integration baseline; merge commit for Member 1 JWT PR #4. |
| feature/member-1-core-backend | d779eb3c785dc25edf9bad7bd262de7047411526 | Member 1 branch; its database, metadata, and auth PRs are already merged into develop. |
| feature/rag-module | 0e6d9857f7f756dfad3a916b74dcd1632aabc96a | Separate branch; not part of develop and not modified. |
| main | 4f86fe4f07a970835d4baa1461c6c0e68450eb23 | Protected by instruction; not modified. |

No remote feature/member-3-pm-kisan branch existed, and no repository tag was returned. Pull requests #1–#4 were closed as merged to develop; no Member 3 M0 PR existed when checked. The remote branch feature/member-3-pm-kisan was subsequently created directly from develop at d87beeb8e5847d7f29b969a54272f658bda3fdee through the connected GitHub integration; M0 files are being committed only there because the local .git directory is not writable.

The latest develop tree contains docs/api-guidelines.md but no docs/member-3/, PM-KISAN research documents, Phase 3 design files, or PM-KISAN implementation. The local untracked workspace contains older M0/research/design documents from prior work; they are not part of the latest shared baseline, were preserved, and are not used as proof of develop capabilities. This is a traceability dependency for future rule work.

## 2. Repository layout and actual technologies

| Area | Evidence from audited develop | Finding |
|---|---|---|
| Backend | backend/pom.xml, backend/src/main/java/com/krishisaarthi/backend, backend/src/main/resources | Java 21 target, Spring Boot parent 4.2.1, Maven project com.krishisaarthi:backend. Existing package root is com.krishisaarthi.backend. |
| Build wrapper | backend/.mvn/wrapper/maven-wrapper.properties | Wrapper 3.3.4 configured for Maven 3.10.2. A local wrapper distribution was not cached and no standalone Maven command was available. |
| Database | docker-compose.yml, application.properties, db/migration | Docker Compose provides pgvector/pgvector:pg17. PostgreSQL is configured by environment-backed properties; whether a database is running or the configured instance is reachable was not verified. |
| Frontend | frontend/package.json, frontend/src | JavaScript/JSX, React and React DOM 19.3.1, Vite 8.4.5, Oxlint; Node v24.21.0 observed. App.jsx is the starter screen. No router or API client is present. |
| Shared API | docs/api-guidelines.md and backend common package | Versioned /api/v1 guidance, ApiResponse success wrapper, ApiErrorResponse error envelope, GlobalExceptionHandler, Bean Validation guidance, OpenAPI configuration. |
| Authentication | backend auth package | JWT bearer authentication, stateless Spring Security resource server, email/password registration and login, BCrypt password hash, and role claim. |
| Migrations | backend/src/main/resources/db/migration | Flyway V1 and V2 migrations exist. |
| CI and tests | backend/src/test; repository tree | One context-load test; no .github/workflows tree and no frontend test script/test files. |

Relevant baseline source paths:

- [backend/pom.xml](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/pom.xml#L6-L99): project coordinates, versions, dependencies, OpenAPI dependency and tests.
- [BackendApplication.java](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/java/com/krishisaarthi/backend/BackendApplication.java#L1-L13): single application entry point.
- [application.properties](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/resources/application.properties#L1-L24): datasource, JPA, Flyway, JWT, CORS and OpenAPI keys. Secret and credential values were not copied or printed.
- [.env.example](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/.env.example#L1-L4): variable names DB_NAME, DB_USER, DB_PASSWORD and JWT_SECRET; values are deliberately omitted here.
- [docker-compose.yml](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/docker-compose.yml#L1-L22): PostgreSQL/pgvector service and health check.

## 3. Backend package and module integration

The Maven group and source package now agree: com.krishisaarthi and com.krishisaarthi.backend. This resolves the package mismatch recorded in the older local Phase 3 files. Keep PM-KISAN inside the existing Spring Boot application; do not create another Maven project or Spring Boot entry point.

A suitable Member 3 root is com.krishisaarthi.backend.schemes.pmkisan, subject to an agreed name if the team has one. The latest shared tree has auth, common, config, and application packages, but no established feature-module package pattern beyond these. Keep PM-KISAN domain logic isolated, reuse the existing common and security infrastructure, and avoid creating a second response or exception convention.

The current API source has an AuthController, but no PM-KISAN controller, case model, service, repository, DTO, rule engine, evidence workflow, or review workflow.

## 4. Database and Flyway

The latest shared branch has a working configuration shape and migrations, unlike the older local main snapshot:

- application.properties defines datasource URL/user/password properties, Hibernate ddl-auto=validate, open-in-view=false, Flyway enabled, and classpath:db/migration. Credential and URL values were withheld.
- docker-compose.yml defines a pgvector/pgvector:pg17 database service, persistent volume, mapped PostgreSQL port, and pg_isready health check. A running service was not verified.
- V1__enable_pgvector_extension.sql enables the vector extension.
- V2__create_users_table.sql creates users with UUID primary key, TIMESTAMPTZ created/updated columns, lower-case email check, unique email, constrained role values, and a role index.
- User entity uses a generated UUID and Instant timestamps. This is an existing convention to follow or explicitly reconcile.
- Flyway files use V<number>__description.sql under backend/src/main/resources/db/migration. V1 and V2 must never be edited or renamed. At the time of a future PM-KISAN migration, check the latest develop and reserve the next number with Member 1; do not assume it will still be V3.

The actual connection, database version, schema ownership, migrations against a clean database, runtime user permissions, and database-backed tests are NOT VERIFIED. The PM-KISAN domain can propose its own additive tables after Member 1 confirms schema/ownership; do not change users or shared authentication tables.

## 5. Authentication and authorization

The shared backend now implements authentication:

- AuthController exposes POST /api/v1/auth/register and POST /api/v1/auth/login. Registration creates a FARMER user; the request cannot choose an elevated role.
- UserRepository looks users up by normalized email. User stores UUID, email, password hash, role, enabled state, and created/updated timestamps.
- AuthService encodes passwords with BCrypt through SecurityConfig and delegates login to Spring AuthenticationManager.
- SecurityConfig is stateless, enables JWT resource-server authentication, maps the role claim to ROLE_ authorities, permits only auth registration/login, Swagger, and health routes, restricts /api/v1/admin/** to ADMIN and /api/v1/expert/** to AGRICULTURE_EXPERT or ADMIN, and requires authentication for all other requests.
- JwtConfiguration validates issuer and HS256. It reads a Base64 secret and requires at least 32 decoded bytes. TokenService sets issuer, issue/expiry time, token ID, UUID subject, email, and role. No secret value is included in this report.
- Current Role values are FARMER, AGRICULTURE_EXPERT, and ADMIN.

This is a real shared identity/authentication baseline, but not a PM-KISAN authorization contract. There is no farmer profile, PM-KISAN case owner, tenant/State scope, assigned reviewer, policy approver, reviewer authority scope, or access decision based on case ownership. A future /api/v1/pm-kisan route would currently fall under anyRequest().authenticated(); authentication alone is insufficient to authorize a case action. Do not assume AGRICULTURE_EXPERT is a legally authorized PM-KISAN reviewer.

Security source references: [SecurityConfig.java](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/java/com/krishisaarthi/backend/auth/security/SecurityConfig.java#L22-L90), [JwtConfiguration.java](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/java/com/krishisaarthi/backend/auth/security/JwtConfiguration.java#L16-L67), [AuthController.java](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/java/com/krishisaarthi/backend/auth/controller/AuthController.java#L17-L46), [AuthService.java](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/java/com/krishisaarthi/backend/auth/service/AuthService.java#L25-L84), [Role.java](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/java/com/krishisaarthi/backend/auth/entity/Role.java#L1-L7).

## 6. API conventions

The shared success wrapper is ApiResponse<T> with success, message, data, and timestamp. ApiErrorResponse contains timestamp, status, error, safe message, request path, and fieldErrors. GlobalExceptionHandler maps validation/malformed requests to 400, missing resources to 404, data-integrity conflicts to 409, authentication exceptions to 401, and unexpected failures to a safe 500 response. docs/api-guidelines.md directs modules to use these types and exceptions, DTOs, Bean Validation, /api/v1 paths, and documented OpenAPI operations.

OpenAPI/Swagger configuration and a configurable CORS origin are implemented. The allowed browser origin defaults to the Vite local origin, and Authorization is allowed as a request header. The UI still has no client or authenticated flow.

The repository does not establish a shared request/correlation ID, pagination cursor/limits, mutation idempotency contract, rate limiting, case-scope error behavior, or a security filter-chain 401/403 response guarantee matching ApiErrorResponse. GlobalExceptionHandler has an MVC AuthenticationException handler, but no explicit AuthenticationEntryPoint or AccessDeniedHandler was found. Verify filter-level authentication/authorization response shape before PM-KISAN endpoints.

References: [API guidelines](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/docs/api-guidelines.md#L1-L83), [ApiResponse.java](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/java/com/krishisaarthi/backend/common/api/ApiResponse.java#L1-L24), [ApiErrorResponse.java](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/java/com/krishisaarthi/backend/common/exception/ApiErrorResponse.java#L1-L27), [GlobalExceptionHandler.java](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/java/com/krishisaarthi/backend/common/exception/GlobalExceptionHandler.java#L26-L189), [CorsConfig.java](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/java/com/krishisaarthi/backend/config/CorsConfig.java#L14-L50), and [OpenApiConfig.java](https://github.com/atharva9282/krishiSarthi/blob/d87beeb8e5847d7f29b969a54272f658bda3fdee/backend/src/main/java/com/krishisaarthi/backend/config/OpenApiConfig.java#L1-L23).

## 7. Frontend, storage, audit and operations

The remote develop frontend is a React/Vite starter with no route library, API client, fetch/axios call, login screen, PM-KISAN view, or test script. Member 2/RAG owns its separate feature branch; it is not merged into develop. No Member 3 frontend change is included in M0.

No file-upload controller, evidence metadata model, private object store, antivirus/malware scanning, quarantine, secure download flow, evidence-access audit, retention/deletion process, or OCR service was found in the remote tree. Do not store evidence in a public path or add uploads to the PM-KISAN branch. Member 1 owns the platform service and security controls; Member 3 owns only scheme evidence semantics and approved module references.

There is no scheme audit entity/event, append-only DB role, external immutable audit sink, audit review process, retention/legal-hold policy, backup/restore procedure, alerting, or error-tracking service in the audited tree. Actuator and Docker healthcheck are present, but they do not establish production monitoring, database backup, restore, or audit guarantees. Timestamp columns in users are not a decision audit trail. A future hash chain alone would not prove completeness or immutability.

## 8. Research and design availability

The latest develop tree does not contain the PM-KISAN Phase 2 catalogue, decision matrix, source traceability, ambiguity/edge registers, terminology model, Phase 3 designs, or final validation report. They exist only in the older untracked local workspace and were not in the audited develop commit. This means shared reviewers cannot verify a future rule implementation from the develop branch yet.

The M0 branch must not silently import those untracked local files or treat them as part of the shared baseline. Member 3 needs a separately scoped, source-safe decision about how to make the approved research baseline available to the team before executable rules are modelled. Until then, no source-specific rule changes can be reviewed from develop.

## 9. Inspection commands and test status

Commands/checks actually attempted:

- git --version — PASS, 2.55.0.windows.3.
- gh --version — NOT AVAILABLE; gh was not found.
- gh auth status — NOT RUN because gh is unavailable.
- git status --short --branch, git branch -a, git remote get-url origin, git rev-parse HEAD, and git rev-parse origin/main — local state/remote inspection only.
- git fetch origin --prune --tags — BLOCKED by local .git/FETCH_HEAD permission denied; no branch was checked out or updated locally.
- Connected GitHub repository/branch/commit/file API reads — PASS; public repository identified, remote branch structure and develop contents inspected, connector reports pull and push permission.
- node --version — PASS, v24.21.0.
- Source/tree searches and safe config-key inspection — PASS; secret values were not displayed.
- Backend Maven test/build — NOT RUN; Maven executable and cached Maven 3.10.2 distribution are unavailable, and wrapper use could download a tool.
- Frontend checks — NOT RUN; frontend/node_modules is absent, and dependencies were not installed.
- Java runtime version — NOT VERIFIED; the attempted java -version command did not return before interruption.
- Docker Compose startup, DB connection, migration execution, security integration, API calls, and backup/restore — NOT RUN/NOT VERIFIED.

The only backend test in develop is BackendApplicationTests.contextLoads. No test can be claimed passed on this audit.

## 10. Audit conclusion

**M0 repository understanding:** PASS WITH LIMITATIONS. The actual latest shared baseline is substantially ahead of the local main snapshot: it includes Member 1’s package alignment, PostgreSQL/pgvector, Flyway V1/V2, JWT auth, shared API types, validation, CORS, and OpenAPI. The integration path is now clearer.

**M0 readiness:** PASS WITH LIMITATIONS. PM-KISAN still lacks domain, case-scope authorization, evidence storage, audit/retention and source documentation on develop. Their owners and gates are documented in the companion contract, decision register, gap report and completion report. M0 does not authorize M1.
