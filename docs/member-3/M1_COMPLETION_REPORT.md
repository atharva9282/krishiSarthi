# M1 PM-KISAN Completion Report

**Status** — PASS WITH LIMITATIONS

## Scope and baseline

M1 establishes plain Java domain concepts and source-linked rule metadata inside the existing backend. The audited shared base was `develop` at `d87beeb8e5847d7f29b969a54272f658bda3fdee`. Work began from `feature/member-3-pm-kisan` at `e36338efa85dc7b40440d86afdf7a62eaad8eb3b`. PR #5 contained five M0 documents and was open against develop.

## Implemented

- Typed case, person, family, parcel and interest references, applicant and family records, land interests and ownership event observations.
- Fact knowledge states that preserve known false, missing, conflicting and stale information separately.
- The five substantive outcome labels without evaluation.
- Immutable rule definitions, source registry and a validated catalogue containing 84 master and 84 original IDs.
- Separate metadata dimensions for substantive, administrative, payment and technical material.
- Domain and catalogue tests plus the model specification and traceability matrix.

## Files

The following files were created. No existing files were modified.

- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/domain/DomainIds.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/domain/KnowledgeState.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/domain/Fact.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/domain/EligibilityOutcome.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/domain/Applicant.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/domain/FarmerFamily.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/domain/SchemeCase.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/domain/LandParcel.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/domain/LandInterest.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/domain/OwnershipEvent.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/rules/FactKey.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/rules/RuleCategory.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/rules/RuleDimension.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/rules/RuleId.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/rules/SourceDocument.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/rules/RuleDefinition.java`
- `backend/src/main/java/com/krishisaarthi/backend/schemes/pmkisan/rules/RuleCatalogue.java`
- `backend/src/main/resources/pmkisan/sources.tsv`
- `backend/src/main/resources/pmkisan/rules.tsv`
- `backend/src/test/java/com/krishisaarthi/backend/schemes/pmkisan/domain/DomainFoundationTest.java`
- `backend/src/test/java/com/krishisaarthi/backend/schemes/pmkisan/rules/RuleCatalogueTest.java`
- `docs/member-3/M1_DOMAIN_MODEL.md`
- `docs/member-3/M1_RULE_MODELLING_SPECIFICATION.md`
- `docs/member-3/M1_RULE_TRACEABILITY_MATRIX.md`
- `docs/member-3/M1_COMPLETION_REPORT.md`

## Validation

- Java 21.0.8 and Maven 3.10.0 were used in the isolated checkout. The project wrapper specifies Maven 3.10.2.
- `mvn -Daether.syncContext.named.factory=rwlock-local -Dtest=DomainFoundationTest,RuleCatalogueTest test` passed 11 tests with zero failures, errors or skips.
- `mvn -ntp -Daether.syncContext.named.factory=rwlock-local -DskipTests package` completed successfully and produced the Spring Boot archive.
- The first offline attempt could not resolve missing dependencies. The online run downloaded them. The package run reported metadata warnings for two configured repositories and still succeeded.
- The full application context test and database migration execution were not run. The existing context test needs a configured database. No database integration result is claimed.
- All 84 master and original ID pairs matched the local Phase 2 source matrix. Catalogue tests check source resolution and uniqueness. The model contains no workflow transition engine.

## Limitations and dependencies

The approved Phase 2 and Phase 3 files used for modelling were present locally as untracked files and absent from the audited shared branch. The metadata records their locators and research limitations. Member 3 and the research reviewer need to publish or formally share the approved baseline.

Member 1 owns the unresolved platform person mapping, case scope, database integration, private evidence service and operational audit controls. Member 3 owns scheme semantics. Effective periods and release approval remain unresolved. Historical provisions and current portal observations retain their qualifications.

## M2 prerequisites

Review the M1 domain and metadata, make the approved research accessible to the team, establish the policy review owner and resolve scope and effective dates for any executable subset. Define the evaluator and aggregation contracts in the authorized later milestone. Case APIs and persistence require their own shared contracts and tests.

## Submission

PR #5 remains open against develop. Pushing this branch adds the M1 commits to its existing diff. The branch was 14 commits ahead and zero behind develop at the pre-commit check. No PR merge or separate PR is part of M1.

M2 has not started.
