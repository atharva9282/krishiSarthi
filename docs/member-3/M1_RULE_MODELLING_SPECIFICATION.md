# M1 PM-KISAN Rule Modelling Specification

## Representation

`RuleDefinition` holds a master ID, original ID, title, category, dimension, candidate input concepts, source documents and locator, provision, applicability and research notes. `RuleCatalogue.load()` reads the packaged UTF-8 research index and validates identifiers, source keys and metadata. The catalogue is immutable after loading.

The files `backend/src/main/resources/pmkisan/rules.tsv` and `sources.tsv` contain the index and source registry. The source locator and temporal notes preserve the research wording and its limitations. Titles and candidate input concepts are implementation labels for review. They do not introduce mandatory documents or additional conditions.

## Coverage and dimensions

The local Phase 2 catalogue contains 84 unique master IDs and 84 unique original IDs. The source matrix contains the same 84 master IDs. M1 retains all entries as metadata.

| Dimension | Count | Treatment |
|---|---:|---|
| SUBSTANTIVE | 25 | Definitions, eligibility, exclusions, exceptions and substantive dates |
| ADMINISTRATIVE | 22 | Registration, verification, records and authority |
| PAYMENT | 23 | Funding, payment, recovery and reconciliation, including the two historical installment provisions |
| TECHNICAL | 14 | NPCI, mapper and APB procedures and observations |

The dimensions organize the implementation. Consult each source locator and research notes for the provision's scope. Batch E's 16 evidence records remain contextual and receive no master rule IDs.

## Version and applicability

`research-1` identifies this metadata format and content revision. It is a draft implementation label. It grants no policy approval or activation. Effective dates remain empty because the inspected sources do not establish a single approved effective period for these definitions. Historical dates in provisions remain in the text and are not treated as activation dates.

A future governed release must establish scope, effective intervals, reviewer approval and evaluator mapping. Definitions with unresolved applicability or legal interpretation require review. No definition is executable in M1.

## Traceability and unresolved assumptions

The source registry retains source identity, date where known, and limitations. Locators preserve PDF indices, printed folios and web access qualifications as recorded in Phase 2. The 2019 refund circular and 2020 SOP remain separate. The undated FAQ is not treated as a current guarantee.

The [master catalogue](../scheme-research/pm-kisan/master-rule-catalogue.md) and [source matrix](../scheme-research/pm-kisan/master-source-traceability-matrix.md) were available locally as untracked files. They are absent from the audited shared branch. Their source-copy and current-applicability limitations remain open. Obtain a reviewed shared copy before activating rules.

The [rule traceability matrix](M1_RULE_TRACEABILITY_MATRIX.md) maps each definition to its source locator and metadata row. No evaluator, aggregation, release activation or decision workflow is implemented.
