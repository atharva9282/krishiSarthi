# M2 Stage 4A — Evidence Vocabulary and Logical Model

**Status:** Proposed, technology-neutral design; not an approved platform contract or implementation.
**Scope:** Evidence observations, scoped assessment results, and their relationship to normalized facts. No PM-KISAN policy rule is added or activated.

## 1. Design principles

Evidence state, fact knowledge state, and eligibility outcome are separate concepts. A document arriving in the system does not itself establish a fact. A check result applies only to its named check and subject. The normalizer may derive a fact only under a reviewed source/check mapping; the evaluator then consumes normalized facts and their provenance context. The aggregator applies its existing reviewed precedence to per-rule results.

The existing eligibility outcomes remain exactly `ELIGIBLE`, `INELIGIBLE`, `CONDITIONAL`, `MANUAL_REVIEW_REQUIRED`, and `INSUFFICIENT_EVIDENCE`. This design adds no outcome. The 84 catalogue entries remain `DRAFT` and non-executable. No production evaluator mapping or release is introduced.

The vocabulary below is proposed domain terminology. It is not government terminology, a universal evidence standard, or proof that the shared platform currently supports these concepts.

## 2. Vocabulary and independent dimensions

Each dimension describes a different question. A single observation can have one value in each applicable dimension. No dimension is an overall “verified” flag.

| Dimension | Proposed values | Meaning and boundary |
|---|---|---|
| **Evidence availability** | `RECEIVED`; `SOURCE_UNAVAILABLE`; `INCOMPLETE` | `RECEIVED` means an item or source observation is available to the system. `SOURCE_UNAVAILABLE` means a named source route was attempted or assessed as unavailable; it does not mean the farmer failed to submit an item. `INCOMPLETE` means received material or an observation cannot be processed as complete for the source route being considered. Route-specific completeness requirements are not defined here. No evidence submitted is represented by absence of an evidence observation (and, where relevant, the existing fact state `NOT_PROVIDED`), not by `SOURCE_UNAVAILABLE`. |
| **Attribution/authenticity assessment** | `NOT_ASSESSED`; `ATTRIBUTION_SUPPORTED`; `AUTHENTICITY_UNRESOLVED`; `REJECTED_WITH_REASON` | `ATTRIBUTION_SUPPORTED` means available information supports attribution to the claimed source or subject for the stated purpose. It is not universal legal acceptance or proof of every document property. `AUTHENTICITY_UNRESOLVED` means authenticity has not been established. `REJECTED_WITH_REASON` records a reasoned rejection of the item/observation under a stated process; it does not establish that the underlying fact is false. Upload alone leaves this assessment `NOT_ASSESSED`. |
| **Verification check outcome** | `NOT_PERFORMED`; `PENDING`; `VERIFIED_FOR_CHECK`; `FAILED_FOR_CHECK`; `UNAVAILABLE` | A result for one named check against one named subject. `VERIFIED_FOR_CHECK` establishes only the result of that check at its recorded time and scope. `FAILED_FOR_CHECK` is a failed check, not a negative substantive fact. `UNAVAILABLE` means the check could not be completed because its provider/source was unavailable; it is distinct from a completed failed check. `PENDING` is not a success or failure. `NOT_PERFORMED` means no check was run. Multiple checks may have different results for the same observation. |
| **Freshness** | `CURRENT_FOR_CHECK`; `STALE`; `UNKNOWN` | Check-specific assessment of whether a result or source observation is current enough for the named check and assessment context. `CURRENT_FOR_CHECK` is not a global claim of authority or validity. No universal expiry duration is defined. A newer record is not automatically more authoritative. |
| **Provenance completeness** | `COMPLETE_FOR_SOURCE_ROUTE`; `INCOMPLETE`; `UNKNOWN`; `NOT_APPLICABLE` | Whether the source information is sufficient to trace the observation for a specified route. The required fields and evidence are determined per approved route. `COMPLETE_FOR_SOURCE_ROUTE` must identify that route and its version/basis; it does not itself establish authenticity or substantive truth. `NOT_APPLICABLE` requires an explicit reason. |
| **Supersession** | No single status enum; a typed relationship between observations | An observation may reference the observation it supersedes, and the earlier observation may reference the later observation. The relationship can record relationship time and a reason/correction reference where available. Supersession preserves both records and their as-of/history context; it does not delete or silently replace the earlier observation. |

**Separate temporal meanings:** `observedAt` is when an observation was recorded; a fact validity interval describes when the asserted fact is said to apply; a check time records when a check occurred; freshness describes whether that check result remains current for a purpose; supersession time describes when the relationship was recorded or became effective if the route can establish that. These times must not be substituted for one another.

## 3. Existing `KnowledgeState` — unchanged

The actual enum at `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/domain/KnowledgeState.java` contains these values and this design preserves them:

| Existing value | Existing domain meaning used here |
|---|---|
| `KNOWN` | A normalized fact has a resolved value. |
| `NOT_PROVIDED` | A fact input has not been provided/established in the relevant context. It is not a statement that the fact is false. |
| `UNAVAILABLE` | The relevant information/source could not be obtained or resolved in the assessment context. It is not a failed substantive condition. |
| `INCOMPLETE` | Information is insufficiently complete to resolve the fact. |
| `CONFLICTING` | Material observations disagree or remain in unresolved conflict. |
| `STALE` | Information is outside its established temporal currency for the context. |
| `NOT_APPLICABLE` | The fact concept does not apply in the stated context; applicability must not be inferred from missing information. |

This design does not add an `UNKNOWN` member to `KnowledgeState`. `UNKNOWN` is a proposed value only for the evidence freshness/provenance dimensions where shown above. A normalizer must preserve the current enum and choose an existing fact state only under its approved mapping and documented conditions.

## 4. Conceptual inventory and relationships

| Concept | Purpose | Status relative to current code |
|---|---|---|
| **Evidence observation** | One immutable claim/item/source observation, with opaque evidence and source references, claimed subject/fact concept, recorded time, optional fact-validity interval, jurisdiction/context and dimension. Carries the independent evidence dimensions above. | Proposed logical concept. Current `FactObservation` is a related in-memory type but does not model all these dimensions or immutability/persistence. |
| **Evidence check result** | A result for one `checkId` and `subjectReference`, with provider/source and version, check time, outcome, supporting references, actor/system where available, and failure/unavailability reason where relevant. | Proposed. Current `FactContext.Verification` has check, subject, provider, source version, `verifiedAt` and references, but no outcome, actor, or reason. |
| **Normalized fact observation** | A versioned normalizer’s assertion about one canonical `FactKey`: existing `KnowledgeState`, optional value only for `KNOWN`, source/evidence references, temporal/context metadata, and normalizer version. It links to zero or more evidence observations and explains the mapping used. | Current `FactObservation` provides part of this shape. Relationship to richer evidence observations is proposed. |
| **Resolved fact** | Resolution for a fact key within one assessment context, retaining state/value and source, evidence, fact and conflict references. It does not independently decide scheme eligibility. | Current `ResolvedFact` and `FactResolver` provide this layer in memory. |
| **Per-rule evaluation** | Result from one explicitly governed evaluator/release using normalized facts and rule-specific mappings. It carries rule status, applicability, reasons, references, and version metadata. | Current `RuleEvaluatorEngine`, `RuleEvaluation`, and `EvaluationResult` provide this layer; no production mapping/release is introduced here. |
| **Aggregated eligibility assessment** | Application of the existing Stage 3 aggregation plan to eligible substantive rule results, preserving separate non-substantive observations. | Current `AssessmentAggregator` and aggregation types provide this layer. This design does not alter its precedence. |

### Relationship description

One evidence observation can support, contradict, or fail to establish a normalized fact. Multiple evidence observations may support the same fact, assert conflicting values, or be superseded by a corrected observation. A check result belongs to the specific observation/subject/check it examined; it is not copied as a blanket verification claim. A normalizer maps evidence observations to a `FactKey` and existing `KnowledgeState` only when an approved route/check mapping supplies the meaning. A `ResolvedFact` combines relevant normalized observations for the assessment context. A per-rule evaluator consumes resolved normalized facts, not arbitrary uploaded material. The aggregator combines per-rule results only under its existing explicit plan.

```mermaid
classDiagram
    class EvidenceObservation {
        +opaqueReference
        +claimedSubject
        +claimOrFactConcept
        +availability
        +attributionAssessment
        +freshnessByCheck
        +provenanceCompleteness
        +observedAt
        +validityInterval
        +supersessionLinks
    }
    class EvidenceCheckResult {
        +checkId
        +subjectReference
        +providerAndSourceVersion
        +checkedAt
        +outcome
        +supportingReferences
        +actorOrSystem
        +reason
    }
    class NormalizedFactObservation {
        +factKey
        +knowledgeState
        +optionalValue
        +normalizerVersion
        +sourceAndEvidenceReferences
    }
    class ResolvedFact {
        +factKey
        +knowledgeState
        +optionalValue
        +conflictReferences
    }
    class PerRuleEvaluation {
        +ruleId
        +status
        +applicability
        +reasonAndSourceReferences
        +releaseAndEvaluatorVersion
    }
    class EligibilityAssessment {
        +oneOfFiveExistingOutcomes
        +separateNonSubstantiveObservations
    }
    EvidenceObservation "1" --> "0..*" EvidenceCheckResult : check scoped to observation/subject
    EvidenceObservation "0..*" --> "0..*" EvidenceObservation : supersession links
    EvidenceObservation "0..*" --> "0..*" NormalizedFactObservation : supports/contradicts, via approved mapping
    NormalizedFactObservation "0..*" --> "1" ResolvedFact : resolved in assessment context
    ResolvedFact "0..*" --> "0..*" PerRuleEvaluation : explicit required-fact mapping
    PerRuleEvaluation "0..*" --> "1" EligibilityAssessment : existing aggregation plan
```

## 5. Evidence state reference table

| Question | Record at observation/check level | What it does **not** mean |
|---|---|---|
| Is material available? | Availability value and item/source reference. | Availability does not establish attribution, check success, or fact truth. |
| Who/what is this attributed to? | Attribution/authenticity assessment with process and reason/reference. | Attribution support does not establish legal sufficiency for every scheme purpose. |
| What did a check establish? | One scoped check result with subject, provider/version, time and references. | Success for check A does not imply success for check B or all properties of the item. |
| Is a result fresh enough? | Freshness relative to a named check and applicable assessment context. | No global expiry duration or “latest always wins” rule is assumed. |
| Can the source be traced? | Provenance-completeness value for a named source route. | Complete provenance is not proof of substantive truth. |
| Has a record been corrected? | Supersession/correction relationship linking both observations. | Supersession does not erase the earlier input from historical assessments. |
| What is known about the fact? | Existing `KnowledgeState`, with value only when `KNOWN`. | Evidence state is not a fact state. |
| What is the scheme outcome? | One of the five existing outcomes, after governed rule evaluations and current aggregation. | Evidence state or payment/admin/technical state is not an eligibility outcome. |

## 6. Worked evidence-to-fact examples

These examples explain the boundary only. They do not define an approved PM-KISAN evidence route, rule, or eligibility result.

1. **Received, no verification:** an item is `RECEIVED`; attribution is `NOT_ASSESSED`; its check is `NOT_PERFORMED`. The normalizer must not create a `KNOWN` fact solely because the item exists. Without an approved mapping, retain no resolved value and use the appropriate existing unresolved state (for example, `INCOMPLETE` only where required content is actually incomplete).
2. **Check pending:** an item is received and a named check is `PENDING`. The fact is not established by the pending check; it must not be marked `KNOWN` from that check or marked false because the check has not completed.
3. **Success is purpose-specific:** check A is `VERIFIED_FOR_CHECK` for its named subject and current result. Check B has not been performed. Only a mapping explicitly requiring check A may use A’s result; check A cannot satisfy check B or establish unrelated attributes.
4. **Failed check:** one check is `FAILED_FOR_CHECK` with its recorded reason. Preserve the result and reference. Do not convert the claim into a negative fact unless a separate, approved source/check mapping establishes that meaning.
5. **External source unavailable:** the attempted route is `SOURCE_UNAVAILABLE`, and its check result is `UNAVAILABLE`. This is distinct from no item being submitted. The fact remains unresolved under the approved route’s handling; no negative fact follows from the outage.
6. **Incomplete provenance:** an item is received, but provenance completeness is `INCOMPLETE` for the identified route. Preserve the item and missing trace information. Do not treat it as authoritative or infer a contradictory fact.
7. **Freshness unknown or stale:** a result has freshness `UNKNOWN`, or `STALE`, for a particular check. Keep that check-specific status. Do not apply a universal time limit, treat a stale record as false, or carry its success into a different check.
8. **Conflicting claims:** two current observations assert different values for the same fact context. Preserve both source/evidence references; the normalized/resolved fact should remain `CONFLICTING` unless an approved resolution process establishes otherwise. Do not select the newest by default.
9. **Superseded observation:** observation B is recorded as superseding A with a correction reference/time. Both remain retrievable. An assessment uses the exact observation versions in its context; a later correction does not rewrite the old assessment input.
10. **No evidence submitted:** there is no evidence observation for the route. The current fact state may be `NOT_PROVIDED` when that accurately describes the input. Do not label the external source unavailable or infer that the substantive condition is false.
11. **Conflicting validity intervals:** two source observations have overlapping or otherwise incompatible validity assertions. Preserve each interval and source. Do not silently choose the interval that produces a preferred outcome; fact resolution remains unresolved/conflicting pending route-specific interpretation.
12. **Administrative/payment item:** a payment or administrative observation remains in its non-substantive dimension. It may be retained as an operational observation, but it must not become a substantive fact or a disqualifier through this evidence model.

## 7. Deterministic test-design scenarios

The following are synthetic design scenarios, not Java tests. They define invariants for future tests and intentionally do not assert any real PM-KISAN eligibility outcome.

| # | Initial evidence state | Check / freshness / provenance | Expected fact-level treatment | Prohibited inference | Unresolved dependency |
|---|---|---|---|---|---|
| 1 | Evidence received. | `NOT_PERFORMED`; freshness `UNKNOWN`; provenance `UNKNOWN`. | No `KNOWN` value from receipt alone; retain the existing unresolved state justified by inputs. | Upload means verified or fact is true. | Approved route/check mapping. |
| 2 | Evidence received. | Check `PENDING`; freshness `UNKNOWN`; provenance identified. | Keep fact unresolved while the check is pending. | Pending means passed, failed, or false. | Check-specific meaning and completion/error contract. |
| 3 | Evidence received with a result for check A. | A=`VERIFIED_FOR_CHECK`, current for A; B=`NOT_PERFORMED`; route provenance complete for A. | Mapping may consume A only if it names A and its subject. B remains unresolved. | A’s success verifies every property or check. | Approved check-to-fact mapping. |
| 4 | Evidence received. | Check `FAILED_FOR_CHECK` with reason; freshness known for that check; provenance complete. | Preserve the failed check result; no negative fact without a separate approved mapping. | Failed check automatically means underlying fact false/ineligible. | Meaning of this check and any authoritative follow-up route. |
| 5 | No result from an attempted external source. | Availability `SOURCE_UNAVAILABLE`; check `UNAVAILABLE`; reason recorded; provenance route named. | Keep the relevant fact unresolved under its existing knowledge state/mapping. | Outage means a disqualifying fact is absent or false. | Provider error semantics and approved source route. |
| 6 | Item received but required trace details are absent. | Provenance `INCOMPLETE`; attribution `NOT_ASSESSED`; check not performed. | Do not establish `KNOWN`; preserve the observation and missing-provenance reason. | Incomplete provenance proves fraud or falsehood. | Route-specific provenance requirements. |
| 7 | Evidence and check result exist. | Freshness `UNKNOWN`; outcome `VERIFIED_FOR_CHECK`; provenance complete. | Preserve check success and unknown freshness separately; mapping determines whether freshness is required. | Unknown freshness means current. | Check-specific freshness policy. |
| 8 | Evidence and check result exist, but no longer current for that check. | Freshness `STALE`; provenance complete. | Preserve the stale state; only the approved normalizer may derive the existing fact state for the assessment date. | Stale evidence is false or universally unusable. | Source/check-specific currency and interval rules. |
| 9 | Two observations make different claims. | Each check may be successful for its own scope; freshness/provenance recorded separately. | Preserve both and resolve as `CONFLICTING` where they assert incompatible values in the same context. | Newer observation automatically overrides older. | Authorized conflict-resolution process and source precedence, if any. |
| 10 | Observation B explicitly supersedes A. | Relationship time and correction reference recorded; both source histories retained. | Assessments retain their exact input references; a future assessment may consume B only under approved mapping. | Supersession deletes A or changes prior results. | Persistence, retention and correction-link contract. |
| 11 | No item submitted and no source lookup attempted. | No evidence observation; no check result. | Use `NOT_PROVIDED` only if that describes the fact input context; otherwise do not synthesize an observation. | No submission equals `SOURCE_UNAVAILABLE` or false. | Case/request collection semantics, if later defined. |
| 12 | Corrected item arrives as a new observation. | New observation links to prior one with correction reason; new checks have their own results/freshness. | Keep both versions and require a new normalization/assessment context for the correction. | Corrected input rewrites an earlier resolved fact or assessment. | Versioned persistence and reassessment contract. |
| 13 | Administrative or payment material is received. | Its operational check/provenance is recorded in that dimension only. | Keep it as an administrative/payment observation; exclude it from substantive fact resolution. | Payment/admin failure establishes substantive ineligibility. | Shared operational status taxonomy and routing boundary. |
| 14 | Two observations have incompatible or overlapping validity intervals. | Each interval, check, freshness and provenance is retained as supplied. | Do not resolve a single valid fact value until an approved temporal/source rule can do so. | Choosing the latest interval or a convenient date is authoritative. | Policy/source interpretation for interval semantics and conflict handling. |

## 8. Interaction with the evaluator and aggregator

The evaluator consumes normalized `ResolvedFact` values and their explicit references/context; it does not inspect arbitrary uploads. Evidence presence alone cannot establish a fact. A check result is usable only for its named check and subject under an approved mapping. Failed, pending, unavailable, stale, incomplete, or conflicting evidence does not automatically become `NOT_SATISFIED`, a disqualifier, or `INELIGIBLE`. Material unresolved conflicts remain available to the existing review/aggregation path.

Administrative, payment and technical observations remain non-substantive. Existing Stage 3 plans and `AssessmentAggregator` precedence remain unchanged. This design neither adds rule mappings nor changes the existing outcome calculation.

### What the current implementation represents

- `KnowledgeState` has seven existing values; `Fact<T>` restricts a value to `KNOWN` and stores evidence references separately from its state.
- `FactContext.Verification` scopes metadata to a named check and subject and carries provider, source version, time, and references; it has no check-result outcome, actor, or failure reason.
- `FactObservation` carries a knowledge state, optional value, optional verification object, fact/evidence/source references, observed time, normalizer version, optional validity endpoints, optional jurisdiction, and `SUBSTANTIVE`/`ADMINISTRATIVE`/`PAYMENT`/`TECHNICAL` dimension.
- `ResolvedFact` can preserve fact/evidence/source references and conflict references. `FactResolver` filters to substantive observations and resolves same-value known observations or marks differing values conflicting.
- The evaluator and aggregator have explicit release/planning boundaries and preserve the five outcomes; the catalogue loader creates all 84 entries with draft governance metadata.

### What it cannot yet represent safely

- Independent availability and attribution/authenticity assessments, per-check outcomes, per-check freshness, route-specific provenance completeness, or typed supersession/correction links.
- A passed/failed/pending/unavailable check result: `FactObservation.verified()` currently tests only whether the optional verification object is present. Presence is not proof of success and must not be interpreted as such.
- Full evidence-history persistence, shared case/person identity, immutable assessment snapshots, or a platform-backed source/evidence contract.
- `FactResolver` currently requires both validity endpoints, an exactly matching jurisdiction and matching normalizer version, and a present verification object for a known observation. Several unresolved/invalid branches return `UNAVAILABLE` and discard some observation references. These are current implementation behaviors, not the proposed universal semantics; this document does not change them.
- A production release or approved mapping for the 84 research catalogue records. `RuleCatalogue.load()` loads metadata with `RuleGovernance.draft()`; no release is created by this design.

These gaps are recorded for later contract resolution and implementation. No existing behavior is silently altered here.

## 9. Invariants and prohibited inferences

1. Evidence state, `KnowledgeState`, per-rule evaluation status, aggregation process status, and eligibility outcome are distinct.
2. Evidence received is not evidence verified, attributed, fresh, complete, or legally accepted.
3. Verification result must name its check and subject; no check result generalizes to another check or subject.
4. Failed check is not automatically a false fact. Unavailable check is not a failed check. Pending and not-performed are neither.
5. Absence of submission is not the same as an unavailable external source.
6. A fact value is present only when its current `KnowledgeState` is `KNOWN`; unresolved states are never silently coerced to false.
7. A newer observation does not automatically win. Conflicting claims and intervals remain visible until governed resolution.
8. Supersession preserves the old observation and historical references; corrections do not rewrite prior assessment snapshots/results.
9. Administrative, payment, and technical states do not enter substantive eligibility evaluation through this model.
10. Only explicit, governed rule mappings may convert normalized facts into per-rule evaluations. All 84 current catalogue entries remain DRAFT/non-executable.
11. Aggregation precedence and the five existing eligibility outcomes do not change in Stage 4A.
12. No check expiry period, source hierarchy, identity mapping, legal acceptance, State pathway, or policy interpretation is inferred here.

## 10. Ownership and decision dependencies

| Concept/work | Primary owner | Dependency / boundary |
|---|---|---|
| PM-KISAN fact concepts, normalized-fact semantics, source-to-fact mapping proposal, rule-facing provenance and non-inference constraints | Member 3 | Competent policy/source authority must approve substantive meanings and check-to-fact mappings before any production evaluator use. |
| Evidence object availability, private storage, version references, access control, actor attribution, security, audit, retention and retrieval | Member 1 | Shared platform contract and implementation; this document defines no storage/provider/API. |
| Check providers, accepted source routes, check meaning, freshness/currency, required provenance and conflict authority | Competent policy/source authority, with Member 1 integration and Member 3 domain mapping | Must be source- and scope-specific; no universal list or duration is established here. |
| Stable person/case identity and authorization scope | Member 1 | Member 3 may refer to shared opaque concepts later but must not create parallel identity infrastructure. |
| Presentation of evidence states separately from fact knowledge, administrative/payment state and eligibility outcome | Member 2, with Member 1 API and Member 3 semantics | Future consumer/API contract; no frontend or endpoint is defined here. |
| Cross-member evidence, normalization, snapshot, correction and replay contract | Members 1 and 3; Member 2 for consumed response/history | Requires explicit agreement and acceptance evidence before Stage 4 implementation. |

## 11. Validation and scope

The design was checked against the actual `KnowledgeState`, `Fact`, `FactContext.Verification`, `FactObservation`, `FactResolver`, `ResolvedFact`, evaluation context/results/engine, release registry, rule governance/catalogue, aggregation classes, and their existing tests. Relevant files are under `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/{domain,evaluation,aggregation,rules}/` and corresponding `backend/src/test/java/com/krishisaarthi/backend/schemes/pmkisan/` packages. Existing M1, M2 Stage 1/2/2B/3, Stage 4 readiness and dependency register documents were reviewed. Local-only Phase 2/3 material remains unpublished and was not changed.

This milestone changes only this Markdown document. No Java source/test, Maven, application/database configuration, migration, API, frontend, catalogue, mapping, evaluator or aggregation file is changed. No Java/backend tests are run because no code changes are in scope. Future tests described in section 7 are design scenarios, not executed tests.

The document is a proposal for review. It does not establish government terminology, policy, source authority, a production contract, an approved evaluator mapping, or a rule release.
