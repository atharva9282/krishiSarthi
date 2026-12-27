# M2 Stage 4C-R — Evidence Domain Remediation and Hardening

## 1. Decision

**PASS WITH LIMITATIONS.** The evidence domain changes compile and the focused and combined Member 3 tests pass. The complete backend suite remains limited by PostgreSQL being unavailable at `localhost:5432`; 13 integration tests fail during Spring context startup with SQL state `08001`, before their assertions run. No assertion failures occurred.

The evidence model is ready for **Stage 4D design** subject to the external contracts below. Stage 4D implementation and evidence-to-fact normalization are not included here.

## 2. Review baseline and finding statuses

The prior independent review decision was **CONDITIONAL PASS**. Statuses below refer to the safe, implemented portion of each finding. “Resolved” means structural behavior has a regression test; it does not imply a government or shared-platform contract has been approved.

| Finding | Status | Cause and remediation | Evidence |
|---|---|---|---|
| H01 — recursive lineage walk | **RESOLVED** | Recursive traversal could overflow on long histories. Replaced with deterministic iterative DFS over recorded edges. | `EvidenceLineageValidator.java`; `EvidenceLineageValidatorTest.validatesLongAcyclicLineageWithoutRecursionAndIsOrderIndependent` (12,000 nodes). |
| M01 — item reference mismatch | **RESOLVED** | Availability item identity was not tied to the observation identity. Construction now rejects a supplied availability item reference that differs from `evidenceReference`. | `EvidenceObservation.java`; existing observation invariants in `EvidenceObservationTest`. |
| M02 — false relationship conflicts | **RESOLVED** | Claims were effectively compared by predecessor, conflating independent relationships. Conflict is now associated with a repeated relationship identity and same-time differing claim; unrelated relationship IDs remain independent. | `EvidenceLineageValidator.java`; `EvidenceLineageValidatorTest.distinguishesDifferentRelationshipsFromConflictingRepeatedRelationshipClaims`. |
| M03 — unsupported “complete” provenance | **PARTIALLY RESOLVED** | External assertions are explicitly tagged and cannot masquerade as local checks. Local route validation recomputes required/present/missing elements from a versioned nonempty manifest and exact provenance snapshot. Actual route manifests remain externally owned. | `ProvenanceAssessment.java`, `ProvenanceAssessmentBasis.java`, `ProvenanceRequirementManifest.java`, `EvidenceProvenance.java`; `EvidenceObservationTest.localProvenanceAssessmentMustMatchVersionedRequirementsAndExactProvenance`. |
| M04 — absent observation context | **PARTIALLY RESOLVED** | Context can now be supplied, not supplied, unknown, or not applicable with an explicit reason. No jurisdiction or semantic meaning is inferred from its opaque reference. The context owner and usable-context requirements remain external. | `ObservationContext.java`, `ObservationContextStatus.java`, `EvidenceObservation.java`; `EvidenceObservationTest.contextAndTemporalBoundsRemainExplicitWithoutChronologyInference`. |
| M05 — duplicate dimensions | **RESOLVED** | Two vocabularies remain for compatibility, with an explicit exhaustive, lossless adapter rather than evaluator coupling or an implicit conversion. | `ObservationDimensionAdapter.java`; `ObservationDimensionAdapterTest`. |
| I01 — lineage scope/identity | **PARTIALLY RESOLVED** | Relationship IDs are validated and duplicate IDs, endpoint mismatches, cycles, missing predecessors, and cross-subject links are diagnosed deterministically. Cross-subject links are reported and retained because case identity and lineage scope are not available in this domain contract. | `EvidenceLineageValidator.java`, `EvidenceLineageIssue.java`, `EvidenceSupersession.java`; `EvidenceLineageValidatorTest`. |
| L01 — ambiguous identifiers | **PARTIALLY RESOLVED** | Evidence opaque tokens reject blank values, surrounding whitespace, and ISO control characters without trimming, case folding, Unicode normalization, or truncation. No maximum length is imposed because no shared identifier limit exists. | `EvidenceIdentifierValidation.java`; updated identifier/value classes and `EvidenceObservationTest.identifiersRejectAmbiguousWhitespaceAndControlsWithoutTruncatingLongValues`. |

## 3. Temporal and immutability decisions

`Instant` remains the representation for observation, assessment, availability, and correction times. Validity endpoints must be both present or both absent, and a reversed interval is rejected. Equal endpoints are allowed. Future, historical, out-of-order, overlapping, or gapped intervals are preserved; chronology, interval inclusivity, freshness, and timezone-derived calendar dates are not inferred.

Observations continue to defensively copy and sort nested collections. Regression coverage mutates caller-owned lists, attempts to mutate returned lists, and checks deterministic ordering, equality, and hash stability. Nested value records and `Optional` references remain immutable.

## 4. Availability, attribution, checks, freshness and correction

- Availability continues to describe receipt/access state only. It does not indicate a true/false fact or eligibility. Existing state invariants remain and supplied item/route references now receive structural token validation.
- Attribution remains scoped to an explicit assessment reference and time. Rejection does not establish fraud, misconduct, or scheme ineligibility. Free-text reasons are kept distinct from opaque references.
- Scoped checks remain per-check results. Check references, scopes, provider/method references, and source references are structurally validated and collection inputs are copied/sorted. No universal verification meaning is introduced.
- Freshness conclusions require an assessment, policy version, and time. No duration or current-date rule is added; check existence and uniqueness remain observation-level invariants.
- Supersession remains non-destructive. Predecessors are retained, pending edges are not treated as recorded cycle edges, and no winner is selected by timestamp or status. The validator reports structural issues rather than resolving claims.
- Provenance distinguishes `NOT_ASSESSED`, `UNKNOWN`, `NOT_APPLICABLE`, `EXTERNAL_ASSERTION`, and `LOCAL_ROUTE_VALIDATION`. Empty local manifests are rejected as structurally non-informative; this does not prescribe required fields for any PM-KISAN route.

## 5. Changed and created files

### Modified source files

- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/evidence/AttributionAssessment.java` — separate reference validation from free-text reason validation.
- `.../EvidenceAvailabilityAssessment.java` — validate opaque item and route references.
- `.../EvidenceCheckId.java` — apply shared opaque-token checks.
- `.../EvidenceLineageIssue.java` — add diagnostics for duplicate relationship IDs, endpoint identity mismatch, and cross-subject relationships.
- `.../EvidenceLineageValidator.java` — deterministic iterative graph validation and scoped conflict diagnosis.
- `.../EvidenceObservation.java` — explicit observation context, item-reference consistency, and retained immutable structural checks.
- `.../EvidenceObservationId.java` — apply shared opaque-token checks.
- `.../EvidenceProvenance.java` — derive supplied provenance elements and validate actor/process references.
- `.../EvidenceSubjectReference.java` — apply shared opaque-token checks.
- `.../EvidenceSupersession.java` — validate relationship and actor/process references.
- `.../FreshnessAssessment.java` — validate policy and assessment references separately from free-text reasons.
- `.../ProvenanceAssessment.java` — distinguish external assertions from locally recomputed route results and verify exact supporting provenance.
- `.../ScopedEvidenceCheck.java` — validate reference fields and preserve free-text reasons.
- `backend/src/test/java/com/krishisaarthi/backend/schemes/pmkisan/evidence/EvidenceObservationTest.java` — provenance, context, temporal, identifier, immutability and existing behavior regression coverage.

### New source and test files

- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/evidence/EvidenceIdentifierValidation.java` — shared structural checks for opaque references.
- `.../ObservationContext.java` and `.../ObservationContextStatus.java` — explicit observation context states.
- `.../ProvenanceAssessmentBasis.java` and `.../ProvenanceRequirementManifest.java` — provenance assertion basis and versioned route requirement input.
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/evaluation/ObservationDimensionAdapter.java` — explicit dimension bridge, not wired into evaluator or normalization flows.
- `backend/src/test/java/com/krishisaarthi/backend/schemes/pmkisan/evidence/EvidenceLineageValidatorTest.java` — long-chain, deterministic ordering, cycle, missing predecessor, cross-subject, duplicate, and conflict cases.
- `backend/src/test/java/com/krishisaarthi/backend/schemes/pmkisan/evaluation/ObservationDimensionAdapterTest.java` — exhaustive mappings and null rejection.

## 6. Tests and build

Executed using Java 21 and the repository Maven configuration:

| Command | Result |
|---|---|
| `mvn -o -B -ntp -Dtest=EvidenceObservationTest,EvidenceLineageValidatorTest,ObservationDimensionAdapterTest test` | **17 tests; 0 failures, 0 errors; BUILD SUCCESS** |
| `mvn -o -B -ntp -Dtest=EvidenceObservationTest,DomainFoundationTest,StageOneDomainTest,RuleEvaluatorEngineTest,AssessmentAggregatorTest,RuleCatalogueTest,RuleGovernanceTest,EvidenceLineageValidatorTest,ObservationDimensionAdapterTest test` | **78 tests; 0 failures, 0 errors; BUILD SUCCESS** |
| Exact required command: `mvn -o -B -ntp -Dtest=EvidenceObservationTest,DomainFoundationTest,StageOneDomainTest,RuleEvaluatorEngineTest,AssessmentAggregatorTest,RuleCatalogueTest,RuleGovernanceTest test` | **72 tests; 0 failures, 0 errors; BUILD SUCCESS** |
| `mvn -o -B -ntp -DskipTests package` | **BUILD SUCCESS** |
| `mvn -o -B -ntp test` | **91 tests; 0 assertion failures; 13 errors** during application-context startup because `localhost:5432` refused the PostgreSQL connection (SQL state `08001`). Affected: `AuthControllerIntegrationTest` (5), `BackendApplicationTests` (1), `FarmerProfileControllerIntegrationTest` (7). |
| `git diff --check` | **No whitespace errors**; Git reports only its LF-to-CRLF working-copy warnings. |

The initial focused run exposed a constructor validation defect: a compact record constructor invoked an instance validator before record fields were assigned. Validation now receives the normalized constructor parameters directly; the focused suite passes after this correction.

## 7. Compatibility and boundaries

No changes were made to `FactResolver`, `RuleEvaluatorEngine`, `AssessmentAggregator`, rule catalogue/governance behavior, eligibility outcome vocabulary, or production rule activation. Search confirmed the evidence model is not called by the evaluator or aggregator. The dimension adapter is isolated and currently referenced only by its tests. No persistence, API, frontend, normalization, or evidence-to-fact workflow was added.

## 8. External dependencies and remaining limitations

1. **Member 1/shared platform:** case identity and the authoritative scope for relating evidence observations are not available here. Cross-subject lineage is therefore diagnostic, not automatically rejected or scoped to a case.
2. **Policy/domain authority:** no approved route-specific provenance manifests, jurisdiction/context semantics, freshness periods, interval inclusivity rules, or authoritative correction-resolution policy are defined by this milestone. External assertions remain visibly external.
3. **Integration environment:** PostgreSQL was unavailable at `localhost:5432`, so the 13 database-backed integration tests could not validate application startup. They showed infrastructure startup errors, not assertion failures.
4. **Identifier limits:** the model rejects whitespace/control ambiguity but does not invent maximum length, case sensitivity, or Unicode normalization rules.
5. **Stage 4D:** no normalization or evidence-to-fact mapping is implemented. Any future design must define supported context, source-route requirements, and provenance/lineage scope before turning observations into facts.

## 9. Final assessment

The confirmed in-scope implementation defects are resolved or safely constrained as stated in the finding table. Domain-owned structural behavior is covered by passing tests. Remaining limitations require external contracts or a functioning PostgreSQL integration environment, so the overall status is **PASS WITH LIMITATIONS**. Stage 4D design may proceed only with the dependencies above explicitly carried forward; this report does not authorize its implementation.
