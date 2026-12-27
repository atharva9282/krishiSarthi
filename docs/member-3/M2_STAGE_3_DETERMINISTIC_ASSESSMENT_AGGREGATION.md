# M2 Stage 3 — Deterministic Assessment Aggregation

## Scope and architecture

Stage 3 adds a pure, in-memory aggregation layer that accepts per-rule `EvaluationResult` values. It does not call evaluators, resolve facts, read a database, access a network, activate rules, or expose an API. The five existing `EligibilityOutcome` values are unchanged. `AggregationStatus` describes whether aggregation could complete and is not an eligibility outcome.

Implementation is in `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/aggregation/`. `AssessmentAggregator` applies a supplied `AggregationContext`; its explicit `RulePlan` maps each rule's evaluation statuses to technical findings. `AggregationResult` retains the process status, optional substantive outcome, stable reasons, rule evaluation records and non-substantive observations. `OutcomeReason` carries stable aggregator reason codes, source reason codes and fact/evidence references.

No production aggregation plan or approved rule release is configured. The 84 catalogue records remain draft and non-executable. Every test mapping and release pin is synthetic and exists only in test code.

## Inputs and output

The context records the assessment date, observation cutoff, jurisdiction, scope, evaluator/normalizer/aggregator versions, an optional approved release pin, expected substantive rule IDs, and a plan for each expected rule. An approved pin must match the requested jurisdiction and scope and contain the assessment date within explicit effective dates. Missing or inapplicable release configuration returns `CONFIGURATION_ERROR` with no `EligibilityOutcome`.

Each `RulePlan` states its dimension, status-to-finding mapping, whether it is a positive requirement, whether exclusion checks and dependencies were reviewed, and explicit dependency and material-exception links. No `EvaluationStatus` is interpreted as a legal finding without that mapping. A missing mapping, missing expected result, unexpected result, duplicate result or context mismatch cannot produce an eligibility outcome.

## Outcomes and aggregation precedence

The outcome vocabulary remains `ELIGIBLE`, `INELIGIBLE`, `CONDITIONAL`, `MANUAL_REVIEW_REQUIRED`, and `INSUFFICIENT_EVIDENCE`.

The sequence below follows §6 of `docs/scheme-design/pm-kisan/eligibility-rule-engine-design.md`. The architecture document labels this procedure normative for the design documents, and the Phase 3 ADRs remain proposed. These are documented architecture principles, not newly asserted government policy.

1. **Release configuration:** no single applicable approved release means `CONFIGURATION_ERROR`; there is no substantive outcome.
2. **Integrity and executability:** missing/duplicate/unexpected results or context mismatch are `INVALID_INPUT` or `NOT_ASSESSABLE`. A required `BLOCKED` or `NOT_EXECUTABLE` result is `NOT_ASSESSABLE`. These process states have no eligibility outcome.
3. **Conflict and authority review:** a material conflict, unresolved applicability, unresolved question or uncleared declared material exception yields `MANUAL_REVIEW_REQUIRED`.
4. **Confirmed disqualifier:** a disqualifier yields `INELIGIBLE` only after its declared exceptions have each been explicitly established as cleared and conflicts were considered. Unrelated missing facts do not erase a confirmed disqualifier.
5. **Required information:** absent a decisive disqualifier or higher-priority review condition, a material missing fact, unavailable source or stale evidence yields `INSUFFICIENT_EVIDENCE`.
6. **Objective condition:** with no disqualifier, conflict or material information gap, a specifically mapped source-defined objective condition yields `CONDITIONAL`.
7. **Positive completion:** `ELIGIBLE` requires every declared positive requirement to be established and each relevant exclusion to be explicitly reviewed with no disqualifier (or shown not applicable).
8. **Uncovered combinations:** a finding not covered by the explicit mapping fails closed with manual review or a non-assessable status; it never defaults to eligibility.

Dependency metadata is checked before substantive precedence. Every plan must explicitly mark dependencies reviewed, including an explicitly reviewed empty set. A missing, unreviewed or unestablished dependency returns `NOT_ASSESSABLE`; dependencies are not assumed satisfied. An exception link clears a potential disqualifier only when the linked result maps explicitly to `EXCEPTION_ESTABLISHED`. An unresolved or missing exception produces manual review. These technical contracts do not invent exception predicates or legal relationships.

## Conflict and evidence handling

`EvaluationStatus.INSUFFICIENT_EVIDENCE` only becomes a missing, unavailable or stale finding through an explicit rule plan; it never becomes a false fact or disqualifier by default. Conflicts in `EvaluationResult.conflicts`, unresolved applicability, and unresolved questions are retained as review conditions. Synthetic tests cover stale and unverified evidence represented as insufficient evidence plus a reason code. The current per-rule model has no distinct `UNVERIFIED` status, so Stage 3 does not claim to distinguish its semantics beyond the provided rule finding.

The aggregator does not infer evidence meaning from a reference alone. Source-specific reason codes, explanations, source references, and fact/evidence references remain available through the retained `EvaluationResult` records and `OutcomeReason` entries.

## Dimension separation

Only explicitly planned `SUBSTANTIVE` rules contribute to the eligibility outcome. Administrative, payment and technical observations are retained separately and do not change the outcome. A payment failure, e-KYC issue, bank/mapping observation, or recovery record cannot independently produce `INELIGIBLE` or clear a substantive finding. This preserves the Phase 2 distinction between substantive eligibility and operational states.

## Determinism and reproducibility

Aggregation has no clock, database, network, mutable global state or input mutation. Rule IDs, references, reasons and evaluation records are sorted and de-duplicated for stable output. Context consistency checks compare assessment date, observation cutoff, jurisdiction, scope, evaluator and normalizer versions, release reference and release version. Identical inputs produce equivalent results.

The current in-memory result is not an immutable persisted assessment snapshot. It retains the supplied evaluation objects and version references, but persistence, canonical snapshot digests and durable historical replay are outside Stage 3.

## Synthetic coverage

`AssessmentAggregatorTest` contains 32 synthetic scenarios covering satisfied requirements, explicit disqualifier, missing/stale/unverified data, material conflict, objective condition, blocked and non-executable evaluations, missing/duplicate/unexpected results, inconsistent contexts, exception resolution and uncertainty, dependency governance, precedence, deterministic repeat/order behavior, non-substantive payment observations, missing or out-of-scope release, and fail-closed uncovered statuses. No synthetic rule or release is registered in production.

Focused regression suite: **61 tests passed** (M1, Stage 1, Stage 2, and Stage 3), including all 32 Stage 3 aggregation scenarios.

## Unresolved questions and limitations

- No approved rule release, production mapping, or production aggregation caller exists. The `ReleasePin.approved` value is a supplied boundary value, not an approval workflow or proof of authority.
- The catalogue does not define approved aggregation mappings, positive-requirement coverage, exception relationships or dependency graphs. Those must be governed before a real outcome can be issued.
- The current per-rule result model does not carry a structured finding sequence or explicit evidence verification state. The aggregation layer cannot recreate those facts.
- No assessment persistence, canonical snapshot, audit event, or historical replay is implemented.
- Phase 2 ambiguities remain unresolved; aggregation does not resolve policy or State-specific questions.

## Validation

- Runtime: Java `21.0.8`; Maven compiler used `--release 21`.
- Stage 3 focused tests: **32 passed**, 0 failures/errors.
- Combined M1/Stage 1/Stage 2/Stage 3 focused suite: **61 passed**, 0 failures/errors.
- Full `mvn.cmd -o -B -ntp test`: **74 tests, 0 assertion failures, 13 errors**. All 13 errors are integration-context startup failures because PostgreSQL at `localhost:5432` refused the connection (`SQL State 08001`): `AuthControllerIntegrationTest` 5, `BackendApplicationTests` 1, `FarmerProfileControllerIntegrationTest` 7.
- `mvn.cmd -o -B -ntp -DskipTests package`: **passed** after the final code changes.
- `git diff --check`: passed after final source and documentation review.

## Next milestone

Stage 4 should not begin until the approved shared research baseline is available to this integration branch, release and mapping governance is defined, and the team decides how to represent verification status and durable assessment snapshots. Stage 3 provides an aggregation boundary only; it does not authorize production eligibility decisions.
