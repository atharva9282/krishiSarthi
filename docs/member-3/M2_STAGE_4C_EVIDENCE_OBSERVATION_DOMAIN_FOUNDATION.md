# M2 Stage 4C — Evidence Observation Domain Foundation

**Status:** Implemented as an additive Member 3 in-memory domain proposal. It is not an approved shared-platform, policy, legal, security, or persistence contract and is not a production evidence-verification system.

## 1. Objective and scope

Stage 4C adds immutable Java types for evidence availability, scoped attribution/authenticity assessments, individual check outcomes, freshness, route-specific provenance completeness, and non-destructive correction/supersession lineage. It adds structural validation and synthetic unit tests. The model does not normalize facts, call providers, evaluate eligibility, or select a winning evidence item.

## 2. Baseline

- Repository: `atharva9282/krishiSarthi`
- Starting remote feature reference: `origin/feature/member-3-pm-kisan`
- Recovery work branch: `recovery/member-3-m2-stage2a`
- Verified starting HEAD and remote feature HEAD: `fb9445ebd501c074d82ab5d4332d895b4781616e`
- Stage 4A and Stage 4B are treated as design proposals, not approved shared contracts.

## 3. Files created and modified

Created 23 domain classes under `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/evidence/`:

- `AttributionAssessment`, `AttributionStatus`
- `CorrectionCategory`
- `EvidenceAvailability`, `EvidenceAvailabilityAssessment`
- `EvidenceCheckId`, `EvidenceCheckStatus`, `EvidenceCheckType`
- `EvidenceDimension`
- `EvidenceLineageIssue`, `EvidenceLineageValidator`
- `EvidenceObservation`, `EvidenceObservationId`
- `EvidenceProvenance`, `EvidenceSubjectReference`, `EvidenceSupersession`
- `FreshnessAssessment`, `FreshnessStatus`
- `ProvenanceAssessment`, `ProvenanceElement`, `ProvenanceStatus`
- `ScopedEvidenceCheck`, `SupersessionStatus`

Created `backend/src/test/java/com/krishisaarthi/backend/schemes/pmkisan/evidence/EvidenceObservationTest.java` and this report. No existing source file was modified.

## 4. Domain model overview

`EvidenceObservation` is an immutable observation with opaque item and subject references, a claim/fact concept label, a context dimension, independent availability and attribution assessments, zero or more independently scoped checks, check-specific freshness assessments, supplied provenance, route-specific provenance completeness, observation and optional validity times, and non-destructive supersession claims.

`EvidenceAvailability` distinguishes `RECEIVED`, `NOT_PROVIDED`, `SOURCE_UNAVAILABLE`, `INACCESSIBLE`, `PENDING`, `WITHDRAWN`, and `INCOMPLETE`. A received item may remain unauthenticated or unchecked. `SOURCE_UNAVAILABLE` requires a named route reference, while `NOT_PROVIDED` cannot point at an item.

Attribution statuses describe only the named assessment scope. Check results are per check and subject; a pass for one check does not mean other checks passed. Freshness conclusions of `CURRENT_FOR_CHECK` or `STALE` require an assessment reference, explicit policy/version reference, and assessment time. No freshness duration is built in.

Provenance elements are typed, but required elements are selected by the supplied route-requirements version. No optional metadata is populated with fabricated defaults. Supersession claims retain predecessor references and relationship metadata. `EvidenceLineageValidator` reports missing predecessors, mixed relationship statuses, duplicate IDs, and cycles; it does not resolve conflicts or rank evidence.

## 5. State and relationship definitions

- Evidence availability is separate from a fact's existing `KnowledgeState`.
- Attribution, check result, freshness, and provenance completeness are separate dimensions and do not imply each other.
- Each check carries its own ID, type, outcome, subject, scope, time, optional verifier/provider/method/reason, and source references.
- A freshness assessment is tied to a check ID; its current/stale conclusion is tied to explicit assessment and policy-version references.
- Provenance completeness is stated against a versioned source-route requirement, not as a universal checklist.
- A supersession claim points from the newer observation to a predecessor and retains both observations. No inference about intent, fraud, truth, or legal superiority is made.
- `SUBSTANTIVE`, `ADMINISTRATIVE`, `PAYMENT`, and `TECHNICAL` are observation dimensions only. This model is not wired into eligibility evaluation.

## 6. Validation invariants

Constructors reject missing mandatory references, blank identifiers, invalid time-bound pairs, reversed validity bounds, received/inaccessible/withdrawn/incomplete availability without an item reference, source-unavailable availability without a route, invalid attribution combinations, incomplete freshness context for a current/stale conclusion, incomplete provenance without a named missing element, overlapping present/missing provenance elements, duplicate check/freshness/relationship IDs, mismatched check subjects, freshness references to absent checks, and self-supersession.

Lineage inspection is deterministic and returns immutable, sorted issues. A structural warning is not an authoritative decision.

## 7. Integration compatibility assessment

No existing evaluation, fact-resolution, aggregation, governance, or catalogue class was changed or called by the new model. The existing seven `KnowledgeState` values and five `EligibilityOutcome` values remain unchanged. Existing per-rule status and aggregation semantics remain untouched. Evidence states are not eligibility outcomes, and non-substantive observations are not introduced as substantive facts.

Stage 4A's `RECEIVED` / `SOURCE_UNAVAILABLE` / `INCOMPLETE` proposal is extended with distinctions requested for unsubmitted, inaccessible, pending, and withdrawn evidence. This is a Member 3 domain vocabulary choice for this proposal; those additional values do not establish a shared platform or policy contract.

## 8. Tests executed

New synthetic test class: `EvidenceObservationTest` — 7 tests passed. It covers availability distinctions, scoped attribution, independent checks and ordering, policy-versioned freshness, provenance states and missing fields, supersession history and structural lineage issues, and cross-dimensional independence.

Combined command (from `backend`, using the existing Maven 3.10.0 installation and Java 21):

```text
mvn -o -B -ntp -Dtest=EvidenceObservationTest,DomainFoundationTest,StageOneDomainTest,RuleEvaluatorEngineTest,AssessmentAggregatorTest,RuleCatalogueTest,RuleGovernanceTest test
```

Result: **68 tests passed; 0 failures; 0 errors; 0 skipped.** This includes the seven Stage 4C tests and existing Member 3 domain, evaluator, aggregation, catalogue, and governance tests.

## 9. Build results

```text
mvn -o -B -ntp -DskipTests package
```

Result: **BUILD SUCCESS**; Java 21 compilation and packaging completed. The generated JAR is ignored build output and is not part of the change.

`git diff --check` is recorded after final review below.

## 10. PostgreSQL and integration limitations

The full backend command `mvn -o -B -ntp test` was run. It reported **81 tests, 0 assertion failures, 13 errors**. All 13 errors occurred while Spring integration contexts initialized and Flyway attempted to connect to `localhost:5432`; the connection was refused (SQL state `08001`). The affected classes were `AuthControllerIntegrationTest` (5 errors), `BackendApplicationTests` (1 error), and `FarmerProfileControllerIntegrationTest` (7 errors). These are shared-backend infrastructure failures, not Stage 4C assertion failures. No PostgreSQL configuration was changed. The Stage 4C and relevant existing Member 3 suite passed independently as recorded above.

## 11. Explicitly excluded features

No JPA/entity mappings, database migrations, repositories, persistence, APIs, controllers, frontend, authentication/authorization, file transfer/storage, OCR, external providers, cryptographic hashing/signatures, snapshots, serialization/replay, evaluator/aggregator wiring, rule activation, policy interpretations, or payment behavior were added. `rules.tsv` and `sources.tsv` were not changed.

## 12. Remaining dependencies

- **Member 1:** shared evidence storage, stable subject/case identity, access control, actor attribution, source/provider contracts, security, audit, retention, and retrieval remain unimplemented and require shared-platform decisions.
- **Member 2:** no frontend/API contract or presentation of evidence states was added; future integration needs an agreed response contract.
- **Policy/domain authority:** source-route requirements, accepted checks, check-to-fact mappings, freshness/currency policy, provenance requirements, conflict authority, and legal meaning remain unresolved and must be approved before any normalization or evaluator use.

## 13. Known limitations

The classes model references and supplied assessments only; they do not prove that referenced artifacts exist or that supplied claims are trustworthy. The lineage validator checks the supplied in-memory collection, so a predecessor omitted from that input is reported as absent rather than looked up. Supersession graph semantics and persistence/history contracts remain proposals. This model must not be treated as an approved shared interface.

## 14. Git and final verification

The starting recovery branch was exactly at the reported remote feature HEAD. The Stage 4C implementation, tests, and initial report were committed as `2326cd3c00694facc34d4e4dcd904471cd400360` (`feat(pmkisan): add evidence observation domain foundation`). That commit was pushed normally to `origin/feature/member-3-pm-kisan`; a subsequent fetch confirmed the remote branch HEAD matched it exactly. This report update records the verified result and will be included in a documentation closeout commit on the same feature branch. The final branch HEAD and clean worktree state are reported in the completion message.
