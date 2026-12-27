# M2 Stage 2 — Deterministic per-rule evaluator

## 1. Scope and starting state

This stage implements an in-memory, per-rule evaluation framework. It does not aggregate rule results into one of the five eligibility outcomes.

The work began from local M1 HEAD 089ad5741eae268c9e4d6c71b015d7221b6b791e with uncommitted Stage 1 files. The fetched remote feature tip was 19bc892e0c2969652c7684370ce3cf22dbf92ac1 and contained 17 evaluator files. At reconciliation, all 17 local and remote files were byte-identical; the evaluator report and behavioral tests described corrections that were not actually present in those files. The recovery branch retained the remote history, merged the three commits from origin/develop, and then corrected the evaluator source and tests. The original workspace was backed up before integration.

The remote implementation invoked evaluators multiple times, accepted observations without complete validity bounds, and included unrelated or stale evidence. The reconciled implementation validates canonical release identity and governance before applicability/evaluator execution; filters future, stale, unverified, context-mismatched and non-substantive observations; requires explicit effective periods; and invokes the registered evaluator once per eligible request. The 17 original remote commits remain intact in history.

The Phase 2 and Phase 3 documents listed in the task were found locally and read. They remain untracked user files. The Phase 2 catalogue, decision matrix and traceability matrix matched all 84 master-to-original ID pairs. These local documents have not been published or independently approved as a shared branch baseline.

## 2. Components

The implementation reuses the M1/Stage 1 catalogue, rule IDs, rule dimensions, source references, governance metadata, fact keys, knowledge states and temporal domain concepts.

The `evaluation` package contains:

- `AssessmentContext` — assessment date, observation cutoff, jurisdiction, scope and evaluator/normalizer versions.
- `FactObservation`, `ResolvedFact`, `FactResolver` — dated observations, provenance and deterministic fact resolution.
- `RuleRelease`, `RuleReleaseRegistry`, `RuleSelection`, `RuleSelectionService` — explicit release lookup and canonical catalogue selection.
- `RuleEvaluator`, `RuleEvaluatorRegistry`, `RuleEvaluation` — allow-listed per-rule evaluator contract and typed resolved inputs.
- `ApplicabilityDecision`, `ApplicabilityStatus` — established, out-of-scope and unresolved applicability.
- `EvaluationStatus`, `EvaluationDecision`, `EvaluationResult` — structured per-rule status and explanation.
- `RuleEvaluatorEngine` — governance gates and exactly-once invocation.

No controller, repository, DTO, persistence or shared-platform component was introduced.

## 3. Evaluation flow and governance gates

For each selected canonical catalogue rule, the engine:

1. Looks up a release explicitly supplied to the release registry. The catalogue loader cannot create a release.
2. Checks that the released definition preserves the canonical rule ID, original ID, dimension, candidate concepts, source associations, locator and research wording.
3. Requires the definition and release to be active, execution-enabled, linked to the same explicit approval reference, and free of unresolved governance questions.
4. Checks definition and evaluator versions, release dates, dependencies, applicable scope and evaluator identity.
5. Returns `NOT_EXECUTABLE` for a rule outside the substantive dimension or with no registered evaluator.
6. Resolves only the evaluator’s declared required facts. The catalogue's `inputConcepts` remain candidate concepts and do not become mandatory facts automatically.
7. Invokes the matching evaluator once after all gates and required facts pass.
8. Returns that rule’s structured result, sources and only the relevant resolved fact/evidence references.

Current catalogue definitions remain `DRAFT`, non-executable, with unknown effective periods. The release registry is empty in application state. No synthetic release is configured outside tests.

## 4. Statuses

`EvaluationStatus` supports `SATISFIED`, `NOT_SATISFIED`, `INSUFFICIENT_EVIDENCE`, `MANUAL_REVIEW_REQUIRED`, `NOT_APPLICABLE`, `BLOCKED` and `NOT_EXECUTABLE`. These are per-rule statuses. They are separate from `EligibilityOutcome`, and the engine exposes no aggregation method.

Missing, unverified, stale, expired, jurisdiction-mismatched or incomplete required facts produce insufficient evidence. A material conflict produces manual review. Release or evaluator contract failures produce blocked results. A rule with no supported evaluator returns not executable. None is translated to a final eligibility outcome.

## 5. Fact resolution and provenance

The resolver considers only substantive observations for a required key. It excludes observations recorded after the explicit timestamp cutoff, requires matching jurisdiction and normalizer version, and treats unknown validity bounds as incomplete. It accepts an observation as current only when both validity bounds are present and the assessment date is within the inclusive interval.

It does not select the newest value as authoritative. Distinct currently valid known values remain conflicting. A `KNOWN` value without a named verification is not accepted as an established input. A known `false` remains false. Future, expired, unverified, irrelevant and rejected observations are not included as supporting evidence. Conflicts retain the competing fact, evidence and source references.

Results retain assessment date and observation cutoff, jurisdiction, scope, rule release and version, evaluator and normalizer versions, rule-definition version, source locators, fact references, evidence references, conflict references, reason codes and unresolved questions. This is in-memory traceability. No persistence, immutable snapshot or digest guarantee is claimed.

## 6. Rule-specific implementations

**No production rule IDs are currently supported by a rule-specific evaluator.** The 84 catalogue rows have candidate input concepts and research text, but no reviewed evaluator keys or approved required-fact mappings. Stage 2 therefore does not invent predicates or convert broad catalogue candidates into mandatory fact requirements.

The test suite registers synthetic evaluators and releases to verify engine behavior. They are isolated test fixtures, do not alter the catalogue and grant no production approval. Each real evaluator will need a reviewed canonical ID, exact required-fact set, applicable scope and period, exception/dependency treatment, source references and a governed release.

## 7. Determinism and limits

Rule selection, required fact keys, fact/evidence/source references, conflict references and result reason codes are ordered deterministically. The assessment date and timestamp cutoff are explicit. The engine does not read current time or access external services, databases or files during evaluation. It does not mutate facts.

Determinism still depends on registered evaluator and applicability implementations honoring their pure-function contract. The code cannot statically prevent a future implementation from using time or external state. No signed approval artifact, release digest, persisted snapshot, concurrent-release selection or production activation service exists.

## 8. Tests and build

Environment: Java 26.0.1 and Maven 3.10.2 from the repository wrapper distribution. Tests were run offline after the wrapper distribution and dependencies were available.

Focused command:

```text
mvn.cmd -o -B -ntp -Dtest=DomainFoundationTest,RuleCatalogueTest,StageOneDomainTest,RuleGovernanceTest,RuleEvaluatorEngineTest test
```

Result: **29 tests passed, 0 failures, 0 errors, 0 skipped**. Coverage includes known false, missing and unverified facts; stale, expired, future and unbounded observations; jurisdiction and normalizer mismatch; competing values; exact validity boundaries; release absence/draft/missing approval/disabled execution; approval date and effective-period gates; applicability; version and identity mismatch; all per-rule statuses; unsupported and non-substantive rules; exactly-once invocation; repeat stability; evaluator failure; evidence filtering; and the fact that all 84 current catalogue entries remain draft and non-executable.

The full backend command mvn.cmd -o -B -ntp -DskipTests package succeeded in the reconciled recovery worktree.

The full backend command mvn.cmd -o -B -ntp test compiled and ran 41 tests: 0 assertion failures and 13 application-context errors. PostgreSQL at localhost:5432 was unavailable; the 13 errors are in the auth, farmer and application-context integration tests. All 29 PM-KISAN domain, governance and evaluator tests passed.

## 9. Unresolved questions and integration limits

- No source-backed, approved executable subset is available. The next implementation review must identify exact rule IDs only after an approved required-fact map and interpretations exist.
- The Phase 2 and Phase 3 research/design documents remain preserved in the original workspace and backup. They were not copied to or published from the recovery branch because their shared-baseline status remains unconfirmed. A shared reviewed copy is still needed for team review and release governance.
- The 17 evaluator commits on the remote feature branch were retained. Their source was compared file by file; the recovery branch now contains validated corrections and behavioral coverage. The three latest develop commits were merged into the recovery branch, preserving authentication/farmer and conversation changes.
- PostgreSQL-backed context tests could not pass without the database service.
- No API, controller, persistence, migration, production release activation, payment workflow or final outcome aggregation was implemented.

## 10. Decision

**M2 Stage 2: PARTIALLY COMPLETE (FRAMEWORK LEVEL).** The deterministic individual-rule framework, focused tests and package build pass. The full backend test suite remains partially unverified because PostgreSQL is unavailable. No production PM-KISAN rule is executable: all 84 catalogue entries remain draft, no approved release is configured, and no rule-specific production evaluator or reviewed required-fact mapping exists.

**Next milestone:** review the evaluator framework and establish a shared approved rule subset and release process. Do not begin final eligibility aggregation until those inputs are approved and the branch changes are integrated and tested against the latest shared baseline.
