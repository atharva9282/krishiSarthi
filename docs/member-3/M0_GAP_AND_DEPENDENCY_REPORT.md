# M0 Gap and Dependency Report

**Baseline:** remote develop at d87beeb8e5847d7f29b969a54272f658bda3fdee  
**Overall M0 status:** PASS WITH LIMITATIONS  
**M1 implementation status:** NOT AUTHORIZED; see final readiness assessment.

## 1. Dependency matrix

| Gap | Evidence/current status | Owner | Blocking scope | Required next action and acceptance |
|---|---|---|---|---|
| Latest develop integration | Remote develop is at d87beeb8e5847d7f29b969a54272f658bda3fdee. Local checkout is main at 4f86fe4f; local fetch cannot write .git/FETCH_HEAD. GitHub CLI absent. GitHub API integration has repository access and push permission. | Member 3 for branch; GitHub connection for remote operations | Branch workflow | Created feature/member-3-pm-kisan from develop at d87beeb8e5847d7f29b969a54272f658bda3fdee using the connected GitHub integration; keep all writes on it. Recheck develop before PR and integrate without force only if it advances. |
| Package/Maven conventions | PASS: com.krishisaarthi:backend, Java 21 target, package com.krishisaarthi.backend. | Member 1 + Member 3 | M1 module skeleton | Confirm module package naming; no second application or Maven project. |
| Database runtime | PASS WITH LIMITATIONS: pgvector/pgvector:pg17 in Compose; configured datasource properties; actual server/connection NOT VERIFIED. | Member 1 | Persistence execution and integration tests | Start approved non-production PG17 test service; prove app connectivity without revealing credentials. |
| Migration conventions | PASS WITH LIMITATIONS: Flyway enabled at classpath:db/migration; existing V1/V2. No PM-KISAN migration. | Member 1 baseline; Member 3 additive PMK migration | M1 persistence | Reserve next sequence from latest develop, review additive schema, run clean migration and constraints test, keep app DDL validate. |
| Shared user/auth | PASS: stateless JWT, BCrypt, User UUID, shared SecurityContext, roles FARMER/AGRICULTURE_EXPERT/ADMIN. | Member 1 | Identity integration | Reuse auth; no duplicate JWT/user store. |
| PM-KISAN identity and object authorization | NOT IMPLEMENTED: no farmer profile, case ownership, tenant/State scope, PMK reviewer, approver or case policy. “Any other request authenticated” is not object authorization. | Member 1 common scope; Member 3 scheme actions; policy authority for reviewer meaning | All case APIs, evidence bytes, assessments, review | Define actor vs beneficiary and a tested scope/action contract; deny cross-case and cross-scope access. Do not infer Agriculture Expert authority. |
| Common API response/version | PASS: /api/v1 guidance, ApiResponse, ApiErrorResponse, GlobalExceptionHandler, validation, OpenAPI. | Member 1 shared; Member 3 PMK DTOs; Member 2 client | PMK endpoints | Reuse wrappers/guidelines; add filter-level 401/403 contract, request ID, pagination/idempotency/date rules if platform has them. |
| Frontend and RAG | NOT IMPLEMENTED in develop for PMK: React/Vite starter, no router/client; feature/rag-module separate. | Member 2 | M6 frontend/RAG integration | Member 2 confirms route/client/auth/explanation contract; Member 3 does not modify frontend or RAG branch. |
| Evidence storage/scanning | NOT IMPLEMENTED: no upload, private store, scan/quarantine, secure download, evidence-access log, retention or deletion. | Member 1 shared storage/security; Member 3 module metadata semantics | Evidence upload/retrieval milestone | Keep upload disabled until storage, malware, authorization, privacy, logging, retention, failure and restore acceptance tests pass. |
| Audit/operations | NOT IMPLEMENTED or NOT VERIFIED: Actuator and DB health check only; no scheme audit, append-only permissions, backup/restore, retention, alerting or restore evidence. | Member 1 platform ops; Member 3 scheme event meaning | Production assessments/releases and evidence audit | Define and test atomic assessment/audit write, restricted roles, access logs, integrity/gap checks and restore reconciliation. |
| Research baseline on shared branch | NOT IMPLEMENTED in develop: no PM-KISAN Phase 2/3 docs in the remote tree. Older local files are untracked and not included in this baseline. | Member 3 + designated research reviewer | Executable rule modelling, traceability and policy release | Separately review and publish or locate the approved, source-traceable research set; preserve local/hosted source limitations. |
| Tests and CI | NOT VERIFIED: only contextLoads test is in tree; no workflow; local Maven distribution and frontend packages absent; no build run. | Member 1 backend/CI; Member 2 frontend; Member 3 scheme tests | M1 acceptance and merge confidence | Run test/build/lint on latest develop in approved environment and provide repeatable CI evidence. No dependency installation occurred during M0. |

## 2. Ownership boundaries

### Member 1 — shared platform

Own backend project metadata, database engine/version/configuration, migration baseline and deployment, shared User/JWT/security, roles and authorization primitives, common API/error/request conventions, private evidence storage/scanning, platform audit, privacy/security operations, backups/restores, monitoring and CI. Existing implementations in develop belong to this shared platform; Member 3 must reuse them and must not modify them without an explicit cross-member change.

### Member 2 — frontend and RAG

Own frontend route/components, API client, authenticated browser integration, evidence UI once a storage contract exists, assessment explanation, status separation, accessibility, and RAG/assistant module. The remote RAG branch is separate and was not edited or merged. Member 3 supplies stable PMK DTO semantics and does not duplicate policy logic in the UI.

### Member 3 — PM-KISAN

Own scheme domain model, research interpretation after reviewed source documents are available, evidence/fact semantics, deterministic rule definitions/evaluators/aggregation, immutable assessment/explanation, scheme review reasons/actions, and additive PMK migrations after platform review. Member 3 does not own platform user identity, JWT, shared roles, database baseline, API wrapper, storage service, audit infrastructure, frontend, or external Government integrations.

## 3. Risk and mitigation

| Risk | Severity | Mitigation |
|---|---|---|
| Local main is older than current shared develop and .git is unwritable. | High for provenance | Use GitHub API to pin and inspect exact develop SHA; create branch from remote develop via connected integration; do not claim local checkout was synchronized. |
| PM-KISAN reports/design files absent from latest develop. | High for rule traceability | Keep executable rules out of M0; arrange source-safe research handoff before M1 rule modelling; do not silently import untracked local files. |
| Authentication exists but no case/beneficiary scope model. | High for confidentiality | Define and test object-level scope before any PMK case API or evidence/assessment read. |
| Expert/Admin roles may not match scheme reviewer/policy authority. | High for unauthorized decision | Require explicit Member 1 role and qualified policy-owner mapping; never infer legal authority from role label. |
| DB is configured but not verified running or tested. | Medium for implementation | Run approved PG17 integration and migration tests before persistence acceptance. |
| Evidence store/audit/retention absent. | High for sensitive evidence and production | Disable upload; require Member 1 security/operations acceptance and restoration/access tests. |
| Tests/CI cannot be run in this environment. | Medium | Report exact limitation; require remote/approved environment test evidence before treating checks as passing. |

## 4. Release and milestone gates

1. **M0 documentation/PR:** capture actual develop baseline, platform contracts, owners, blockers and limitations only.
2. **M1 domain foundation:** requires explicit M1 authorization. Package/database foundation exists, but confirm case subject reference and expose no endpoint without scope tests.
3. **Rule modelling/execution:** requires approved research documentation on shared branch, verified source/scope/date, rule review owner and deterministic test oracle.
4. **Evidence upload/retrieval:** requires Member 1 private storage, scanning, access audit and retention approval.
5. **Production auditability:** requires Member 1-controlled DB permissions, transaction-linked audit, backup/restore and operational ownership.
6. **Frontend integration:** Member 2 owns and begins only against agreed API/auth DTOs.

## 5. M0 completion judgment

Owners and acceptance criteria are explicit. The backend baseline is stronger than the older local main snapshot and supports a coherent modular integration. However, unverified runtime tests, unresolved PMK-specific authorization, missing shared research artifacts, and absent evidence/audit operations remain visible. Overall verdict is **PASS WITH LIMITATIONS**; no M1 implementation is included.
