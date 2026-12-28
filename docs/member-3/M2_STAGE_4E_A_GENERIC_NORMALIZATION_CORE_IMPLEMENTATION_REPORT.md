# M2 Stage 4E-A — Generic Normalization Core Implementation Report

**Status:** Generic, policy-neutral, in-memory evidence-to-fact normalization core implemented and unit-tested.

**Branch:** `feature/member-3-pm-kisan`  
**Baseline:** `28515cee63cc955779d07bd454baa25e864f1776`  
**Authorization:** M2 Stage 4E-A generic core only; no production mappings, eligibility behavior, platform integration, database changes, or production activation.

## 1. Pre-implementation decision on POL-012 through POL-016

The Stage 4D design and review remediation already specify sufficient technical behavior for a generic engine:

- POL-012 normalization statuses: explicit status enum with exact success/no-fact outcomes; implemented as `NormalizationStatus`.
- POL-013 many-to-one semantics: deterministic conflict preservation; no silent winner selection; implemented for aggregated values.
- POL-014 structural invalidity boundary: structurally invalid input yields `INVALID_EVIDENCE`; valid observations that cannot normalize yield unresolved statuses; implementation aligns with Stage 4C construction-time validation.
- POL-015 successful verification representation: `ScopedEvidenceCheck.status == VERIFIED_FOR_CHECK` is the only treated success; `FactContext.Verification` presence is metadata only and not treated as proof.
- POL-016 jurisdiction handling: jurisdiction is explicit from `NormalizationContext`; mismatched required jurisdiction blocks mapping; no inference from arbitrary strings.

No implementation of affected behavior was blocked by these decisions. External policy decisions remain OPEN and are not implemented.

## 2. Files created and modified

Created:

- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/normalization/NormalizationStatus.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/normalization/NormalizationContext.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/normalization/EvidenceToFactMapping.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/normalization/NormalizedFactObservation.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/normalization/NormalizationResult.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/normalization/EvidenceToFactNormalizer.java`
- `backend/src/test/java/com/krishisaarthi/backend/schemes/pmkisan/normalization/EvidenceToFactNormalizerTest.java`
- `docs/member-3/M2_STAGE_4E_A_GENERIC_NORMALIZATION_CORE_IMPLEMENTATION_REPORT.md`

Modified: none.

Preserved: all eight untracked Stage 4D documents.

## 3. Architecture and class responsibilities

Package: `com.krishisaarthi.backend.schemes.pmkisan.normalization`

- `NormalizationContext` — pinned assessment inputs: assessment date, observation cutoff, jurisdiction, scope, normalizer version, optional pinned mapping version.
- `EvidenceToFactMapping` — explicit, parameterized mapping declaration: mapping ID/version, source route, required checks/status/dimensions, freshness/provenance/context/validity/jurisdiction requirements, output `FactKey` and dimension, `EvidenceToFactConversion` function, lifecycle/approval/release/effective period, and `usable(context)` gate.
- `EvidenceToFactMapping.ConvertedFact` — conversion output: existing `KnowledgeState` plus optional value only when `KNOWN`.
- `EvidenceToFactNormalizer.NormalizationRequest` — immutable input container.
- `EvidenceToFactNormalizer` — deterministic in-memory normalizer: filters usable mappings, rejects ambiguous mappings, validates evidence requirements, applies conversion, preserves source/evidence references and lineage, marks output safe only for exact `SUCCESS` with at least one normalized observation.
- `NormalizedFactObservation` — wraps existing `FactObservation` plus evidence observation ID, mapping ID/version, supporting/conflicting references, and normalization reasons.
- `NormalizationResult` — per-fact-key result: normalization status, normalized observations, reason codes, unresolved questions, mapping/version references, source/evidence/conflict references, and `safeForFactResolution`.

Pipeline: `EvidenceObservation` → `EvidenceToFactNormalizer.normalize` → `NormalizationResult` → normalized `FactObservation` compatible with existing `FactResolver` input contracts.

## 4. Tests executed and results

Run command:
```
.\mvnw.cmd -o -B -ntp -Dtest='EvidenceToFactNormalizerTest,DomainFoundationTest,StageOneDomainTest,RuleEvaluatorEngineTest,AssessmentAggregatorTest,RuleCatalogueTest,RuleGovernanceTest,EvidenceObservationTest,EvidenceLineageValidatorTest,ObservationDimensionAdapterTest' test
```

Result: 87 tests run, 0 failures, 0 errors, 0 skipped; build success.

Focused new tests: 9 tests for `EvidenceToFactNormalizerTest`, all passed:
- missing mapping returns `MISSING_MAPPING` and unsafe result
- deterministic repeated normalization
- verification presence is not verification success
- one-to-one mapping produces `KNOWN` fact with lineage
- conflicting evidence preserved as `CONFLICTING_EVIDENCE` and unsafe
- missing provenance returns `INSUFFICIENT_PROVENANCE`
- jurisdiction mismatch blocks mapping
- empty evidence with usable mapping returns `SUCCESS` with no facts
- non-substantive observation does not produce substantive fact

No synthetic mapping is treated as approved government policy.

## 5. Build result

`.\mvnw.cmd -o -B -ntp -DskipTests package` — BUILD SUCCESS. No PostgreSQL-dependent integration tests were run or claimed.

## 6. Compatibility with existing FactResolver and EvidenceObservation

- Uses existing `FactObservation`, `FactContext.Verification`, `FactKey`, `KnowledgeState`, `EvidenceObservation`, `ScopedEvidenceCheck`, freshness, provenance, observation context, and dimension types unchanged.
- Does not modify `FactResolver`, `RuleEvaluatorEngine`, `AssessmentAggregator`, `RuleRelease`, or catalogue governance.
- Normalized facts preserve `ObservationDimension`; non-substantive dimensions remain outside substantive eligibility facts.
- Normalization does not call external services, databases, or storage.

## 7. Explicitly excluded production behavior

- No PM-KISAN source-to-fact mappings are implemented or approved.
- No eligibility decisions are produced.
- No draft rule activation or release governance changes.
- No real source adapters, storage, audit, retention, or API contracts.
- No database or network access.
- No winner selection for contradictory evidence.
- No jurisdiction inference or freshness thresholds.
- No production eligibility-affecting behavior.

## 8. Known limitations

- Generic core only; production mappings require policy/domain authority approval.
- Member 1 shared-platform contracts (identity, evidence storage, audit, retention, API, database) remain open.
- Integration testing depends on PostgreSQL availability and Member 1/Member 2 contracts.
- Deterministic unit tests use synthetic fixtures and parameterized mappings only.

## 9. Remaining dependencies

All `DR-4D-M1-*`, `DR-4D-M2-*`, `DR-4D-POL-*`, and `DR-4D-INF-*` records in `docs/member-3/M2_STAGE_4D_DEPENDENCY_RESOLUTION_PLAN.md` remain OPEN for implementation beyond the generic core and for production activation. No register status was changed because no external contract evidence exists.

## 10. Final Git status

Working tree clean except intended untracked Stage 4E-A implementation, test, and report files plus the eight existing Stage 4D documents. No commits or pushes were performed by this report.