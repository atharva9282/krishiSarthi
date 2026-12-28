# M2 Stage 4B — Assessment Snapshot and Canonical Serialization Specification

**Status:** Proposed, technology-neutral specification. It is not an approved persistence, API, security, or shared-platform contract.
**Scope:** Logical immutable assessment snapshots, canonical representations, integrity digests, historical replay, and correction lineage. Documentation only; no Stage 4 implementation is started.

## 1. Executive summary and scope

An assessment must preserve the exact domain, evidence, normalized facts, rules, and software versions that produced its results. Without this record, reading current database rows later can silently substitute newer family or land information, changed evidence, or changed rules. A historical result could then appear to have been produced from inputs that were never used.

Historical reproducibility means that a stored assessment can be inspected with its original inputs and, if every exact artifact is still available, deterministically recomputed using the pinned rule release and component versions. A digest or reference list alone is not a snapshot and does not make missing artifacts available.

This document proposes a logical snapshot and serialization contract. It does not create a persistence model, table, repository, API, serializer, digest implementation, release, or replay service. No production rule release or approved evaluator mapping currently exists. Stage 4A’s evidence vocabulary remains proposed. Member 1 platform contracts and policy/domain decisions remain dependencies.

## 2. Snapshot design principles

1. **Immutable history:** Once recorded, a snapshot and its stored result are not silently edited.
2. **Explicit input versions:** Every material case, family, land, ownership-event, evidence, and normalized-fact input is tied to its exact version/reference or recorded as unavailable/incomplete.
3. **Exact rule pinning:** A replay identifies one approved release, its immutable version/digest, selected rule-definition versions, mappings, scope, and effective period. The current release is never substituted.
4. **Exact execution pinning:** Record evaluator registry/build, per-rule evaluator IDs and versions, normalizer, aggregator, schema, and serializer versions needed to reproduce the result.
5. **Separate decisions and audit:** Decision inputs/results are distinct from actor, recording, and audit metadata. Audit metadata must not silently change the decision-input digest.
6. **Deterministic serialization:** Equivalent logical content under one schema/serializer version has one canonical byte representation independent of insertion order or runtime defaults.
7. **Explicit correction lineage:** Corrected inputs produce a new snapshot linked to its predecessor, with a changed-input manifest and reason where available.
8. **No silent historical mutation:** Original inputs, results, and digests remain inspectable after correction or a later rule release.
9. **Fail closed for missing artifacts:** If exact historical material is missing, report that replay is unavailable or partial; do not substitute current or approximate material.
10. **Privacy by reference:** Store opaque references and only decision-relevant normalized values. Avoid duplicating raw sensitive identity or document contents in snapshots, digests, or logs.
11. **Outcome/status separation:** Snapshot quality/replay states, aggregation process status, per-rule status, evidence dimensions, `KnowledgeState`, and eligibility outcome are distinct.

## 3. Logical assessment snapshot model

This model is a logical inventory. It does not prescribe Java classes, database fields, table names, APIs, storage providers, or identifier formats.

### 3.1 Assessment identity and lineage

Proposed fields:

- Opaque assessment ID and snapshot schema version.
- Snapshot creation time, assessment date, and observation cutoff time.
- Jurisdiction and assessment scope.
- Optional predecessor assessment reference, correction/reassessment reason, and changed-input manifest.
- Proposed snapshot quality status: `COMPLETE`, `INCOMPLETE`, `NOT_REPRODUCIBLE`, or `INVALID` (defined in section 4).

The assessment date and cutoff are decision context. Creation/recording times are audit metadata. They must not be substituted for one another.

### 3.2 Case and domain input references

The snapshot references, rather than recreates, Member 1-owned identity and case concepts:

- Shared case/person reference and exact case version.
- Family-history version(s), land-interest version(s), ownership-event version(s), and other material domain versions.
- An immutable reference manifest with the reference kind, opaque ID, version, and artifact locator/integrity reference when available.

Member 3 must not introduce a parallel identity system. Current `domain.AssessmentContext` already carries version-reference lists for case, family, land, fact, and evidence inputs, but this is an in-memory context and not a persisted snapshot guarantee. `FamilyHistory` contains versioned membership observations; `LandInterest` has an optional version; `OwnershipEvent.Details` has a version and distinct event, record-entry, and operational dates. None decides policy meaning by itself.

### 3.3 Evidence and fact inputs

Use Stage 4A’s proposed vocabulary exactly and preserve each dimension separately:

- Evidence observation references and versions.
- Availability: `RECEIVED`, `SOURCE_UNAVAILABLE`, or `INCOMPLETE`.
- Attribution/authenticity assessment: `NOT_ASSESSED`, `ATTRIBUTION_SUPPORTED`, `AUTHENTICITY_UNRESOLVED`, or `REJECTED_WITH_REASON`.
- Each scoped check result: check identity, subject, provider/source and version, check time, outcome (`NOT_PERFORMED`, `PENDING`, `VERIFIED_FOR_CHECK`, `FAILED_FOR_CHECK`, or `UNAVAILABLE`), references, actor/system when available, and reason.
- Check-specific freshness: `CURRENT_FOR_CHECK`, `STALE`, or `UNKNOWN`.
- Provenance completeness: `COMPLETE_FOR_SOURCE_ROUTE`, `INCOMPLETE`, `UNKNOWN`, or `NOT_APPLICABLE`, tied to a route and its version/basis.
- Supersession/correction links with both observation references, relationship time, and reason/correction reference where available.
- Normalized fact observations with canonical fact key, existing `KnowledgeState`, optional value only when state is `KNOWN`, validity interval, jurisdiction, normalizer version, and source/evidence references.

Availability, attribution, verification, freshness, provenance, supersession, and fact knowledge are independent. Evidence receipt or one check’s success does not establish a fact. A missing evidence artifact is explicitly marked in the manifest; it is not replaced by a current artifact.

### 3.4 Rule and execution references

When a governed production release exists, the proposed snapshot must pin:

- Approved rule-release ID, immutable release version, and release digest.
- Selected rule IDs and immutable definition versions, source references/limitations, approved jurisdiction/scope, and effective period.
- Required-fact mappings, evaluator registry/build digest, and each evaluator ID/version.
- Normalizer, aggregator, snapshot schema, and canonical serializer versions.

These are future requirements, not current production capabilities. The current catalogue has 84 `DRAFT`, non-executable definitions; catalogue candidate input concepts are not approved required-fact mappings. The release registry is in-memory/explicit injection and no production approved release is configured. A snapshot must not label a synthetic test release as production approval.

### 3.5 Evaluation and aggregation results

The logical result section contains:

- Per-rule evaluation records in stable rule-ID order, including applicability decision, per-rule status, stable reason codes, rule/fact/evidence/source references, dependencies/exceptions, unresolved questions, release and evaluator versions.
- Separate administrative, payment, and technical observations; they are not substantive eligibility facts by default.
- Aggregation process status and ordered aggregation reasons/contributing rule IDs.
- Optional eligibility outcome only when aggregation status permits an outcome, restricted to the five existing values: `ELIGIBLE`, `INELIGIBLE`, `CONDITIONAL`, `MANUAL_REVIEW_REQUIRED`, `INSUFFICIENT_EVIDENCE`.

Current `EvaluationResult` carries rule status, applicability, reasons, references, scope/date/cutoff, evaluator/normalizer/release/definition versions. `AggregationContext` carries the supplied release pin, expected substantive rule IDs, rule plans, and component versions. `AggregationResult` separates its `AggregationStatus` from an optional `EligibilityOutcome` and retains rule evaluations and non-substantive observations. These are in-memory values, not a durable snapshot.

### 3.6 Integrity and audit metadata

Proposed integrity values:

- Canonical decision-input digest.
- Canonical result digest.
- Canonical snapshot digest.
- Immutable reference manifest and its version.

Proposed audit metadata:

- Actor reference (not duplicated identity data).
- Creation and recording times, kept distinct.
- Audit-event reference.

Decision inputs include assessment scope/date/cutoff, exact material input references and normalized values/states, evidence/check representations actually consumed, rule/mapping/release pin, and execution versions that affect decisions. Results include ordered per-rule evaluations and aggregation output. Audit-only actor and event references do not affect the decision-input digest. Whether they contribute to the entire snapshot digest is a contract choice; this proposal includes them in the snapshot envelope so that changes to recorded metadata are detectable, while keeping input and result digests stable. Digest fields themselves are excluded from the bytes they digest to avoid circularity.

## 4. Snapshot completeness requirements

These proposed snapshot quality statuses are not existing code statuses, eligibility outcomes, or aggregation statuses.

| Proposed status | Definition |
|---|---|
| `COMPLETE` | At creation, required fields, decision-input/result sections, version manifest, rule/execution pins, and required references are present and internally consistent; canonical representation and digests validate. This describes snapshot completeness at creation, not a promise that every artifact will remain retrievable forever. |
| `INCOMPLETE` | At creation, one or more required logical fields or version/reference entries are absent or explicitly unresolved. The snapshot may still preserve what was known and the returned result, but must not be represented as a complete reproducibility record. |
| `NOT_REPRODUCIBLE` | The snapshot was structurally complete or its result was stored, but a required historical artifact is currently unavailable, so exact replay cannot be completed. Original retrieval/partial inspection may still be possible. |
| `INVALID` | Canonical structure/schema is malformed, a reference/version manifest is internally inconsistent, a required pin contradicts the stored context, or a digest fails verification. Do not replay or trust it as an intact snapshot. |

Proposed status precedence: a structural or digest inconsistency is `INVALID`; otherwise a creation-time omission is `INCOMPLETE`; otherwise missing exact historical artifacts at replay time is `NOT_REPRODUCIBLE`; only a fully populated, consistent record is `COMPLETE`. A missing rule-release artifact, evaluator build, normalizer, aggregator, evidence version, domain version, or historical source material can prevent exact replay. A source that was unavailable at original assessment time is a recorded input condition; a source artifact that later disappeared is a replay-availability limitation. Neither is repaired by substituting current data.

## 5. Canonical serialization specification

The following is a proposed canonical form, not an existing API or approved wire contract. A schema version defines required fields, types, ordering, and normalization rules. The serializer must either produce canonical bytes or fail with a recorded serialization failure; it must never silently omit an unsupported decision-relevant value.

### 5.1 Deterministic rules

1. **Encoding and framing:** UTF-8; no byte-order mark; fixed schema-defined object structure; no insignificant whitespace in canonical bytes. One document is one complete value with no trailing data.
2. **Field order:** Each schema version defines one explicit field order for each object. Implementations must not rely on runtime/map iteration order. Unknown fields are rejected or handled only by a documented newer schema; they are not silently dropped.
3. **Object/map order:** Map keys use the schema’s canonical key ordering (for example, Unicode code-point lexical order after normalization). Enum-keyed maps use the exact serialized enum token order defined by schema.
4. **Collections:** Semantically unordered collections are sorted by stable canonical key (rule ID, reference kind+ID+version, reason code, or check ID+subject as appropriate), then de-duplicated only where the schema explicitly says they are sets. Semantically ordered sequences preserve their declared order. Input insertion order never controls bytes.
5. **Identifiers:** Stable opaque IDs/references are serialized exactly as assigned under their owning contract. Do not derive new IDs from personal values or display labels.
6. **Absent, null, and empty:** Each field is declared required, optional, or nullable by schema. Required fields must be present. Optional omission and explicit `null` are distinct and must not both encode the same meaning. Required collections use `[]` when empty; an absent collection is invalid. `null` is not a substitute for `UNKNOWN`, `NOT_PROVIDED`, or another explicit state.
7. **Unresolved states:** Serialize state tokens explicitly. Keep `KnowledgeState` separate from evidence/check/freshness/provenance dimensions. Do not serialize an absent fact value as `false` or a default enum.
8. **Dates and times:** Dates use `YYYY-MM-DD`. Instants are normalized to UTC and a fixed precision declared by schema (proposed: microseconds); values with finer precision are rejected or deterministically rounded only if an approved schema rule says how. Do not use local timezone or locale formatting.
9. **Numbers:** Integers use base-10 without leading zeroes except zero. Decimal values use base-10 plain form (no exponent); scale and rounding are schema-defined. Do not round silently. Normalize negative zero only where the logical numeric type defines it as equivalent to zero.
10. **Strings:** Normalize text to Unicode NFC before escaping/encoding. Use one schema-defined escaping convention. Do not trim, case-fold, or otherwise change semantic string content unless the owning field’s contract explicitly requires it.
11. **Enums:** Use exact stable symbolic tokens, not localized labels, ordinal positions, or display text.
12. **Versioning:** Schema and serializer versions are explicit in the envelope and digest domain. A schema change that changes canonical bytes requires a new version; old canonical bytes remain interpretable by the pinned serializer where available.
13. **Transient data:** Exclude thread IDs, object identity, memory addresses, map implementation, log timestamps, UI labels, retry counters, and unrecorded runtime state. Include any runtime dependency that can change the decision as a pinned execution input instead.
14. **Failure:** Missing required fields, invalid intervals, unsupported value types, ambiguous absent/null meaning, or inconsistent ordering inputs cause serialization failure and no success digest. Preserve the failed attempt as audit metadata if the approved audit contract supports it.

### 5.2 Illustrative canonical fragment

The following is a compact logical example only. It does not specify an endpoint, production ID format, approved release, real PM-KISAN rule, or serialization library. A real serializer would apply the schema-defined field order and omit whitespace from canonical bytes.

```json
{"schemaVersion":"snapshot-v1","assessment":{"assessmentDate":"2026-01-31","cutoff":"2026-01-31T18:00:00.000000Z","jurisdiction":"example-scope","scope":"synthetic-test"},"inputs":{"case":{"id":"opaque-case-ref","version":"case-v3"},"factObservations":[{"factKey":"SYNTHETIC_FACT","knowledgeState":"INCOMPLETE","value":null,"evidenceRefs":["opaque-evidence-v2"]}]},"execution":{"ruleRelease":{"id":"synthetic-test-only","version":"v1"},"normalizerVersion":"norm-v1","aggregatorVersion":"agg-v1","serializerVersion":"canonical-v1"}}
```

The fixed schema field sequence, stable opaque references, sorted reference list, explicit state, explicit `null`, ISO date, UTC timestamp with fixed precision, and explicit component versions avoid dependence on insertion order, locale, runtime defaults, or current release selection. `synthetic-test-only` must never be interpreted as a production approved release.

## 6. Digest and integrity model

The following digests are separate, domain-labeled values. The production algorithm and key/attestation design remain undecided and belong to Member 1 security/platform review. No cryptographic algorithm or key-management scheme is selected here.

| Digest | Proposed canonical input |
|---|---|
| **Decision-input digest** | Schema/serializer version; assessment date, cutoff, jurisdiction and scope; exact domain/evidence/fact references and versions; normalized fact states/values actually supplied; applicable evidence/check dimensions actually consumed; rule release, selected definitions, mappings and effective scope; evaluator, normalizer and aggregator versions that affect the result. Exclude actor/audit-only metadata. |
| **Result digest** | Schema/serializer version; ordered per-rule results, applicability, statuses, reason/source/fact/evidence references, unresolved questions and dependency/exception findings; aggregation process status, ordered reasons and optional five-valued outcome; non-substantive observations retained in the result. |
| **Snapshot digest** | Canonical snapshot envelope containing the decision-input and result sections, reference manifest, lineage and included audit metadata, excluding digest fields themselves. This detects changes to the snapshot envelope under the pinned schema/serializer. |

Digest comparison can detect that canonical bytes differ when the same canonicalization and digest contract is used. A matching hash alone does not prove legal authenticity, authority, authorization, confidentiality, correct source interpretation, or tamper-proof storage. Storage access controls, immutable/versioned persistence, audit, and any cryptographic authenticity mechanism require separate approved contracts.

Hashing low-entropy identifiers or personal values can enable guessing or correlation. Do not expose raw personal values or their unsalted/public hashes in logs, URLs, metrics, or public responses. Prefer opaque references in canonical manifests and keep sensitive artifacts behind private access controls. Whether keyed digests or signatures are required, how keys are held, and who can verify them are unresolved Member 1/security decisions.

Each manifest entry should identify the artifact kind, opaque reference, version, canonical representation version if applicable, and integrity reference only where the owning source/storage contract provides one. A digest of a missing artifact does not recreate the artifact.

## 7. Historical replay and reproducibility

### 7.1 Proposed exact replay procedure

1. Retrieve the exact historical snapshot and its recorded snapshot/schema/serializer versions.
2. Validate the schema and canonical representation; reject unsupported or malformed content.
3. Recompute and compare the snapshot/input/result digests and validate the immutable reference manifest.
4. Resolve exact historical case, family, land, ownership-event, evidence, and normalized fact versions referenced by the snapshot.
5. Resolve the exact approved rule release, its artifact/digest, rule-definition versions, applicability and required-fact mappings.
6. Resolve the exact evaluator registry/build, per-rule evaluator versions, normalizer, aggregator, and serializer versions.
7. Recompute from frozen inputs only, without contacting live sources or consulting current rows/releases.
8. Canonicalize the replay result with the pinned serializer.
9. Compare the replayed result/digest with the stored result and classify any discrepancy.
10. Record replay status and discrepancies as a new audit/replay record where supported; never modify the original snapshot.

### 7.2 Prohibited replay behavior

- Do not substitute today’s family membership, land interests, case data, evidence, or source responses.
- Do not use today’s rule release in place of the pinned release.
- Do not silently use a newer evaluator, normalizer, aggregator, schema, or serializer build.
- Do not query live sources during deterministic replay.
- Do not use an LLM or nondeterministic external service as an unrecorded decision dependency.
- Do not replace missing historical artifacts with approximate or semantically similar material.

### 7.3 Retrieval, inspection, replay, and reassessment

- **Original assessment retrieval:** show the stored historical snapshot/result without recomputing it.
- **Exact deterministic replay:** recompute only if all exact artifacts and versions are available and validate; compare result without changing the original.
- **Partial historical inspection:** display stored information that remains available while clearly marking missing references/artifacts. Proposed replay condition: `HISTORICAL_INPUT_UNAVAILABLE`. It is a replay/availability condition, not an eligibility outcome or existing aggregation status.
- **New assessment after correction:** build a new snapshot with the corrected input/version and predecessor lineage. This is a new decision under its own pinned context, not a replay of the old assessment.

## 8. Correction and reassessment lineage

Corrected evidence, family history, land interests, ownership-event facts, or an approved interpretation must produce a new assessment when it changes an input or applicable rule context. The new snapshot records:

- A new opaque assessment/snapshot ID.
- Predecessor assessment reference.
- Correction or reassessment reason, when available.
- Changed-input manifest identifying old and new references/versions, without copying unnecessary personal content.
- New input, result, and snapshot digests under the new pinned versions.
- The exact rule release and execution versions used for the new assessment.

The original snapshot and result remain retained according to approved retention/legal requirements and remain independently retrievable. A rule release superseding an old release does not retroactively replace the old release in historical replay. Member 1 owns durable append-only/version storage and audit/retention mechanics; policy authority determines any required correction treatment; Member 2 eventually needs to distinguish original assessment, correction, reassessment, and replay display.

## 9. Worked synthetic examples

No example asserts a PM-KISAN policy result.

| Example | Original snapshot contains | Change | New snapshot? | Exact replay possible? | Never substitute |
|---|---|---|---|---|---|
| 1. Unchanged-input replay | Exact case/fact/evidence versions, release and component versions, canonical stored result and digests. | No input or artifact changes. | No; replay is a comparison record, not a new assessment. | Yes, if every pinned artifact is available and validates. | Current versions for any pinned input. |
| 2. New evidence after assessment | Original evidence manifest and normalized facts as recorded at the original cutoff. | A new evidence observation/check arrives later. | Yes, if an assessment is requested using it; link predecessor and new observation. | Original replay remains possible if the old artifacts exist. | New evidence into original cutoff/input. |
| 3. Family-history correction | Exact prior family-history version and membership observations. | Corrected family-history version is accepted under the relevant authority. | Yes, as a reassessment with changed-input manifest. | Original replay remains possible if old family version/artifacts exist. | Current family grouping into the earlier assessment. |
| 4. Land-interest validity correction | Exact prior land-interest and ownership-event versions and their distinct dates. | Corrected land-interest validity/evidence version is recorded. | Yes, as a new assessment if used. | Original replay remains possible while exact earlier artifacts are available. | Updated land record or today’s ownership interpretation. |
| 5. Release superseded later | Pinned release ID/version/digest, definitions, mappings and evaluator versions. | A later approved release supersedes it. | Not for historical replay; a new assessment uses the new release only if requested. | Yes, only if old release/build artifacts remain available. | New release or evaluator for old replay. |
| 6. Required historical evidence unavailable | Snapshot records exact evidence version/reference and stored original result. | Referenced artifact is unavailable under current access/retention. | No replacement snapshot can recreate an exact replay. A later assessment may use a genuinely new observation and must be new. | No; return `HISTORICAL_INPUT_UNAVAILABLE` and permit partial inspection only. | Similar/current evidence or a digest alone as a substitute. |

## 10. Deterministic test-design scenarios

These are future synthetic test designs only. They are not executed Java tests and do not include real policy predicates.

| # | Initial condition | Operation | Expected result | Prohibited behavior |
|---|---|---|---|---|
| 1 | One valid synthetic snapshot object with pinned schema/serializer. | Canonicalize twice. | Identical bytes and digest under the same versions. | Runtime-dependent field ordering. |
| 2 | Same logical unordered references inserted in different orders. | Canonicalize each. | Identical bytes after schema-defined sorting. | Preserve arbitrary map/set insertion order. |
| 3 | Optional field omitted in one object and explicitly null in another. | Validate/serialize. | Follow schema’s single declared representation; reject ambiguous form. | Treat absent and null as equivalent without a rule. |
| 4 | Required collection is empty in one object and absent in another. | Validate/serialize. | `[]` is valid where allowed; absent required collection is invalid. | Replace absent with empty silently. |
| 5 | Same instant expressed with a different local timezone/precision. | Normalize to canonical timestamp. | Same UTC fixed-precision representation only under the declared conversion rule; reject unsupported precision if conversion is undefined. | Locale/time-zone-dependent output. |
| 6 | Decimal values use alternate forms that the pinned schema defines as semantically equivalent. | Canonicalize. | Schema-defined plain decimal representation; no silent rounding. | Exponent/scale-dependent bytes or changed numeric meaning. |
| 7 | The snapshot’s pinned schema version is unavailable to the replay service. | Attempt exact replay. | Mark `NOT_REPRODUCIBLE`; do not reinterpret fields. | Parse as the current schema by guesswork. |
| 8 | Manifest omits a required case/family/land version at snapshot creation. | Validate snapshot. | Mark `INCOMPLETE`; do not resolve current rows as substitutes. | Fall back to the current domain row. |
| 9 | Referenced evidence version cannot be retrieved. | Replay. | `NOT_REPRODUCIBLE` with `HISTORICAL_INPUT_UNAVAILABLE`; original result remains inspectable. | Substitute current evidence. |
| 10 | Pinned rule-release artifact is missing. | Replay. | Not reproducible; retain stored result. | Use latest release. |
| 11 | Pinned evaluator build is unavailable. | Replay. | Not reproducible; report missing build. | Use a newer evaluator silently. |
| 12 | Stored canonical bytes no longer match recorded digest. | Validate before replay. | `INVALID`; stop exact replay and record discrepancy. | Trust/repair bytes without provenance. |
| 13 | Manifest reference/version contradicts the pinned input reference in the snapshot. | Validate manifest. | Mark `INVALID` and retain the discrepancy. | Resolve to whatever current version shares the same logical ID. |
| 14 | Only actor/audit metadata changes; decision inputs/results remain identical. | Recompute digests. | Decision-input digest remains unchanged; snapshot digest changes under the proposed envelope rule. | Let actor metadata silently alter decision inputs. |
| 15 | A material normalized fact value/version changes. | Canonicalize a new input envelope. | Decision-input digest changes. | Reuse old input digest. |
| 16 | Exact old release/build and artifacts are all available. | Replay after a newer release is published. | Replay uses old pinned release/build and compares against stored result. | Resolve current release by default. |
| 17 | A live source now returns a different value. | Exact replay. | No live request occurs; replay uses frozen historical material only. | Consult live source or LLM during replay. |
| 18 | Corrected evidence is recorded after an assessment. | Reassess with new input version. | New snapshot ID, predecessor link, changed-input manifest and new digests; prior bytes/result unchanged. | Mutate old snapshot or erase old outcome. |
| 19 | Administrative/payment observation changes while substantive inputs do not. | Build decision-input envelope under current dimensions. | It remains separately recorded and does not enter substantive decision inputs unless an explicit approved contract says otherwise. | Convert payment/admin status into a substantive rule input by default. |
| 20 | Serializer version changes but logical inputs do not. | Serialize with a new version. | New serializer-version pin and deterministically versioned bytes/digest; old version remains required for exact old replay. | Label new bytes as old serializer output. |

## 11. Security, privacy, and retention

- Use opaque case/person/evidence/artifact references owned by the shared platform; do not copy identity infrastructure into Member 3.
- Do not include raw Aadhaar or bank details in snapshots/logs unless a separately approved secure design explicitly requires a minimal representation. Keep raw evidence content in private evidence storage, not duplicated in a decision snapshot by default.
- Enforce private evidence retrieval and case-level authorization through Member 1’s shared security boundary. Snapshot references do not grant access.
- Encryption, key custody, digest/signature choices, role-based access, audit events, retention/deletion, legal hold, backup/restore, and artifact-availability guarantees are unresolved Member 1 and competent policy/legal authority decisions.
- Corrections append a new assessment and do not erase prior history. Deletion/retention obligations may require access controls, redaction, or controlled erasure, but the applicable legal/policy rule is not inferred here.
- Replay results and discrepancies may reveal sensitive information; access must be restricted and audited under a future accepted platform contract.
- Backups must preserve the versioned artifacts needed for the stated replay guarantee. If retention or restore causes a referenced artifact to be unavailable, mark replay unavailable rather than claiming exact reproducibility.

## 12. Ownership and dependencies

| Owner | Responsibility in this proposal | Decisions still required |
|---|---|---|
| **Member 3** | Domain snapshot content; decision-input definitions; rule/evaluation traceability; canonical logical ordering requirements; replay/correction semantics; synthetic test scenarios. | Approve scheme meanings only within reviewed source authority; do not invent policy or shared storage/API behavior. |
| **Member 1** | Database persistence; immutable storage/version references; shared IDs and authorization; transaction boundaries; evidence storage; encryption/key custody; audit; retention/deletion; backup/restore; API/platform integration. | Publish actual contracts and demonstrate them with implementation/configuration and tests before production snapshot work. |
| **Member 2** | Historical assessment display; predecessor/correction relationships; distinction between original result, replay, partial inspection, and reassessment; replay discrepancies. | Agree future request/response/display semantics after Member 1 API and Member 3 domain contracts exist. |
| **Policy/domain authority** | Rule approval and source authority; historical interpretation; policy-specific correction treatment; legal retention/deletion requirements. | Establish the competent approval/source route and approve rule/date/evidence meanings. |
| **Joint** | Snapshot schema boundary; stable version/reference semantics; canonical serializer and digest envelope; replay guarantees; error/status representation and cross-member integration. | Explicit acceptance by owners; a proposal alone does not resolve these decisions. |

## 13. Implementation readiness gates

Technical design completion is not implementation readiness. Stage 4 snapshot implementation should remain blocked until each gate has objective evidence:

1. **Shared identity/version contract:** Member 1 provides stable opaque references, case scope authorization, version retrieval, and access-denial tests.
2. **Evidence contract:** Stage 4A’s evidence dimensions are reviewed and connected to a Member 1 storage/reference contract; check outcomes and route-specific provenance/freshness meanings are accepted by the competent authority.
3. **Rule governance:** Competent approval process, selected rule definitions, required-fact mappings, evaluator registry/build pins, effective scope, release manifest, and attributable approval evidence exist. Unresolved rules remain DRAFT.
4. **Snapshot schema:** Members 1 and 3 agree required logical fields, reference manifest, completeness statuses, correction lineage, and handling of unavailable artifacts; Member 2 accepts the consumer-facing distinctions.
5. **Canonical representation and digest:** Serializer/schema versions, canonical vectors, null/absence and ordering rules, digest boundaries, privacy review, and integrity failure behavior are accepted. No personal data is exposed through public hashes/logs.
6. **Immutable persistence and audit:** Member 1 demonstrates append-only/version-preserving storage, transaction behavior, audit, retention/legal-hold decisions, backup/restore, and secure retrieval.
7. **Historical replay/correction:** Exact artifact retrieval, old-version execution, no-live-source replay, mismatch reporting, and new-snapshot correction behavior have accepted scenarios and implementation tests.
8. **Integration acceptance:** Member 1 API/error/authorization contract and Member 2 historical/replay/correction presentation contract are versioned and accepted with contract tests.

No gate is complete just because this specification exists. Current recommendation: Stage 4B design can be reviewed as a proposal; Stage 4 snapshot implementation is **not ready** while shared platform, rule approval, serialization/integrity, retention, and integration contracts remain unresolved.

## 14. Validation and final recommendation

### Existing capabilities inspected

- `Fact`, `FactContext`, `FactObservation`, `ResolvedFact`, `FactResolver`, and both domain/evaluation `AssessmentContext` types.
- `FamilyHistory`, `LandInterest`, and `OwnershipEvent` version/validity concepts.
- `EvaluationResult`, `RuleEvaluation`, `RuleRelease`, `RuleReleaseRegistry`, and `RuleEvaluatorEngine`.
- `AggregationContext`, `AggregationResult`, `AggregationStatus`, `OutcomeReason`, and `AssessmentAggregator`.
- Rule catalogue/governance classes and corresponding domain, evaluator, catalogue, and aggregation tests.
- Stage 1, Stage 2, Stage 2B, Stage 3, Stage 4 readiness/dependency, and Stage 4A documentation.

The code confirms in-memory assessment/evaluation/aggregation contexts and results with some explicit dates, references, scopes, and version strings. `domain.AssessmentContext` carries several version-reference lists and optional predecessor reference; it is not a persisted snapshot. `EvaluationResult` and `AggregationResult` retain traceable in-memory results; no canonical serializer, digest implementation, immutable snapshot repository, durable replay service, or production release exists. Stage 4A remains a proposal. `RuleCatalogue.load()` assigns `RuleGovernance.draft()` to each of the 84 definitions; no production mapping or approved release is introduced here.

### Scope and validation

Validation performed: the actual enum source contains the seven listed `KnowledgeState` values and the five listed eligibility outcomes; the catalogue has 84 master rows and `RuleCatalogue.load()` assigns `RuleGovernance.draft()` to each loaded definition. No production mapping/release was introduced. The staged diff contains only this intended Markdown file, and `git diff --check` passed. No Java/backend tests were run because no code was changed; section 10 contains test designs only, not executed tests.

**Recommendation:** Stage 4B is complete as a design specification when its document validation passes. It does not authorize Stage 4 implementation. Keep the next step within separately authorized documentation/design work or wait for the listed shared-platform and policy decisions; do not begin implementation automatically.
