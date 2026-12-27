# M2 Stage 1 — Domain and rule-governance hardening

## Scope and baseline

Stage 1 extends the plain Java PM-KISAN model. It adds no evaluator, aggregation, rule activation, persistence, API, or payment workflow. The five eligibility outcomes remain unchanged. The feature branch was at `089ad5741eae268c9e4d6c71b015d7221b6b791e` and `origin/develop` at `c080f49eccc8469200fa00ebbc86a772a1bbf812` at the start of this work. No new develop commits were found since that reference. The branches remain diverged; no merge was needed to incorporate new changes during this stage.

The Phase 2 and 3 documents used for this work are local untracked files under `docs/scheme-research/pm-kisan/` and `docs/scheme-design/pm-kisan/`. They were preserved. Their publication and approval as a shared baseline remain team decisions. The M1 review and workspace assessment identified the gaps addressed here.

## Temporal facts and history

`Fact` preserves the distinction between a known value, including false, and an unresolved state. Optional `FactContext` identifies the fact key, observation time, validity, jurisdiction, normalizer version and a named verification with its provider, version, time and references. A known value alone makes no verification claim. Legacy facts without context remain explicitly unqualified. `FactObservations` retains competing keyed observations without selecting a winner.

`DateWindow` uses inclusive date bounds as a local representation convention. Missing bounds are unknown. A date outside a known bound is outside; otherwise a window with an unknown bound cannot establish that a date is within it. No freshness or policy date is inferred. The team must confirm any source-specific boundary convention before evaluation.

`FamilyHistory` retains separately versioned membership observations and their intervals, relationship claims and recording times. It permits conflicting observations and multiple versions for one person. A current family grouping does not prove a past grouping. `LandInterest` retains validity and an optional version; `OwnershipEvent.Details` separates event, record-entry and operational dates and links multiple interests with pre-event, post-event or related roles. Unknown operational dates and unresolved relationships remain unknown. These records make no legal determination about succession or eligibility.

## Rule governance and sources

`RuleGovernance` separates lifecycle, execution eligibility, release approval reference, applicability, dependencies and unresolved questions. Draft, reviewed, approved, active and superseded are local lifecycle labels. An active definition requires an explicit approved-release reference, reviewed scope and bounded period with evidence, reviewed dependencies and no unresolved questions. Execution eligibility also requires active status. These checks validate the shape of supplied metadata; they cannot establish that a release was genuinely approved. Approval and source interpretation remain external team responsibilities.

All 84 catalogue entries load as draft, non-executable metadata with unknown effective dates. No release is approved or activated by loading the catalogue. Historical dates and limitations remain in the original text. `RuleSourceReference` associates each source with its own locator; document-level references may lack a page. The original locator string remains available, including contextual references. The existing `rules.tsv` and `sources.tsv` are unchanged. Batch E context is not promoted into catalogue rules.

## Independent observations and reproducibility

`SchemeObservations` keeps administrative, payment and technical reports in separate typed collections. Topic names are application labels and reported values retain their source wording. A payment failure, recovery, e-KYC, bank linkage, mapper observation or file response cannot produce a substantive outcome in this model. `EligibilityOutcome` remains separate.

`AssessmentContext` can reference case, family, land, fact and evidence versions, assessment date, scope, jurisdiction, rule release, evaluator and normalizer versions, source references and an optional predecessor. These are in-memory references. No snapshot persistence, reference resolution, digest verification, assessment calculation or audit workflow is implemented.

## Validation

The PM-KISAN unit suite covers legacy invariants, temporal boundaries and unknown bounds, named verification, conflicting observations, membership history, multiple succession interests, distinct dates, independent status reports, draft governance and source associations. Catalogue tests retain the 84-ID checks. Synthetic governance metadata is used only to test validation; no catalogue rule is activated.

Relevant tests were run with Java 21 and the locally available Maven 3.10.0 in offline mode. `-Dtest=DomainFoundationTest,RuleCatalogueTest,StageOneDomainTest,RuleGovernanceTest test` passed 19 tests with no failures, errors or skips. The 84 master/original ID pairs matched both local Phase 2 files.

`-DskipTests package` initially failed in the workspace because stale compiled output contained two application classes. The same package command succeeded in a fresh temporary copy of `src` and `pom.xml`. Existing build output was preserved. Full application-context and database integration tests were not run.

## Remaining decisions and limitations

- The team must establish the reviewed shared Phase 2 baseline and confirm policy interpretations, scope, source currency and release approval before activation.
- The bounded-period requirement deliberately leaves open-ended periods unestablished. Any representation for explicitly open-ended periods needs a reviewed convention.
- Provenance references and version references are supplied values. Source validation, version resolution and immutable storage require later integration.
- Temporal normalization, materiality, exception evaluation, precedence, and treatment of conflicting evidence remain unimplemented. The Phase 3 design remains the reference.
- Synchronizing the diverged feature branch with `develop` would require a normal merge commit. No merge was performed during this stage. Integrate safely before submission and rerun tests on the combined baseline.
- Shared API, persistence and full application integration remain outside Stage 1. No database integration or production readiness is claimed.

## Decision

Stage 1 is **PASS WITH LIMITATIONS**. Deterministic eligibility evaluation remains subject to explicit authorization, reviewed rule applicability and the outstanding integration decisions.
