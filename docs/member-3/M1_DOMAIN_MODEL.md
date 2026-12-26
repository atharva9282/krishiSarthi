# M1 PM-KISAN Domain Model

## Scope

The domain is a plain Java module under `com.krishisaarthi.backend.schemes.pmkisan`. It models case facts and research metadata without persistence, HTTP endpoints, evaluation or external integrations.

## Concepts and relationships

| Concept | Representation | Meaning |
|---|---|---|
| Case | `SchemeCase`, `CaseId` | A workspace for an applicant and a family observation. It does not establish registration or approval. |
| Applicant | `Applicant`, `PersonId` | A person reference within the model. No mapping to the platform user or a government identity is established. |
| Family | `FarmerFamily`, `Member`, `Role` | Recorded members and their source-defined roles. A role can be unresolved. Duplicate person references in one grouping are rejected. |
| Land | `LandParcel`, `LandInterest` | Parcels and recorded interests remain separate. Classification and holder can be unresolved. A record does not settle legal ownership. |
| Ownership event | `OwnershipEvent` | An asserted event type and date with links to interests. Event and record-entry dates remain independent. |
| Fact | `Fact<T>`, `KnowledgeState` | A known value or an unresolved state with evidence references. Only `KNOWN` carries a resolved value. |
| Outcome | `EligibilityOutcome` | The five Phase 2 substantive outcome labels. M1 provides vocabulary only. |

The source defines husband, wife and minor children for the ordinary family unit. Nonstandard family composition requires review. An unresolved role is not an assertion that someone belongs to the source-defined unit. The model imposes no acreage threshold, parcel aggregation or identity mapping.

## Knowledge and outcome boundaries

`NOT_PROVIDED`, `UNAVAILABLE`, `INCOMPLETE`, `CONFLICTING`, `STALE` and `NOT_APPLICABLE` retain different reasons for lacking a resolved value. A known Boolean false is a value, not a missing fact. Conflicting references remain attached to the fact. No conversion to an eligibility outcome is implemented.

The outcome vocabulary keeps `INSUFFICIENT_EVIDENCE` and `MANUAL_REVIEW_REQUIRED` distinct from `INELIGIBLE`. Registration, verification, bank mapping, payment, credit and recovery remain separate concerns. No government status is inferred.

## Design decisions and limits

IDs are typed UUID references local to this model. The platform person and case association remains a shared decision. Collections are copied and duplicate references are rejected where the relationship requires uniqueness. The model carries source references without fetching or processing documents.

Phase 2 [terminology](../scheme-research/pm-kisan/terminology-and-state-model.md) and [decision matrix](../scheme-research/pm-kisan/eligibility-decision-matrix.md), and Phase 3 [domain design](../scheme-design/pm-kisan/domain-model-and-database-design.md) informed these representations. Those research files were available in the local workspace as untracked files and were absent from the audited remote branch. Their availability to shared reviewers remains a dependency.
