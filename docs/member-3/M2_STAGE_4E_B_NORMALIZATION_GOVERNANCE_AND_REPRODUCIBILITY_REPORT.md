# Stage 4E-B — Normalization Governance and Reproducibility

## Status

Implementation is complete and verified for the in-scope Stage 4E-B work.

- Focused Stage 4E-B suite: **63/63 passing**
- Non-integration backend suite: **141/141 passing**
- Package build: **SUCCESS** (141 tests, 0 failures, 0 errors; jar produced)
- Full backend suite: **154 tests, 0 failures, 13 errors** — all 13 are PostgreSQL connection-refused context-load failures in `BackendApplicationTests`, `AuthControllerIntegrationTest`, and `FarmerProfileControllerIntegrationTest`. After supplying the compose credentials, the root cause is Flyway `Connection refused` at `localhost:5432`; there are no assertion failures.
- `git diff --check`: no whitespace errors (CRLF normalization warnings only).
- Integration prerequisites are present: `docker-compose.yml` uses `pgvector/pgvector:pg17`, port 5432, `DB_NAME`/`DB_USER`/`DB_PASSWORD`, a named volume, and a `pg_isready` healthcheck; `.env.example` is tracked with placeholders; `.env` is gitignored; `backend/src/test/resources` is empty, so integration tests use the main `application.properties` and require `DB_PASSWORD`/`JWT_SECRET` plus a reachable `localhost:5432`.

The full suite cannot reach 0 errors in this environment because no PostgreSQL server/container is running and no Docker/Podman/WSL2 runtime or PostgreSQL binaries are available. With the compose/.env credentials supplied, all 13 failures are Flyway `ConnectException: Connection refused` at `localhost:5432`; the remaining issue is database availability, not placeholder or configuration failure. Starting PostgreSQL (for example with the tracked `docker-compose.yml` once Docker Desktop is installed) and rerunning `mvn test` is the only remaining verification step for those three integration classes.

## Repository state and safety

- Work used: `C:\Users\Sarthak Walunj\Desktop\krishiSarthi-member3-stage4d` on branch `feature/member-3-pm-kisan`, baseline `bedad938b5cbf89ceb8bee1033ab581e82492551`.
- The main checkout `C:\Users\Sarthak Walunj\Desktop\krishiSarthi` was on unrelated branch `appmod/java-upgrade-20261228132901`, whose commit `6d270cd` removes the Member 3 implementation from an older base. That branch/worktree was not used, modified, reset, or pushed. All work was preserved in the Member 3 feature worktree.
- Stage 4D documents and `MEMBER_3_SESSION_HANDOFF.md` remain preserved and untracked. They were not staged or committed.
- No reset, clean, stash, rebase, force-push, or overwrite of existing files was performed.

## Reported issues and root causes

| Reported issue | Classification | Finding and resolution |
|---|---|---|
| Constructor validation too strict | Production defect | `EvidenceToFactMapping` required a non-blank approval reference and approval date for every lifecycle, and did not tolerate null `Optional` link fields. Approval is now required only for `APPROVED`/`ACTIVE`; `DRAFT`/`REVIEWED`/terminal mappings may omit approval linkage. Null `Optional` link fields are normalized to `Optional.empty()`; `SUPERSEDED` still requires a superseding version and `REVOKED` still requires a revocation date. |
| `NormalizationResult` constructor arity mismatch | Stale/obsolete report | The working tree already contained the corrected 11-parameter `NormalizationResult` (including `releaseReference`), and all call sites compiled. The 4E-A baseline had 10 parameters; Stage 4E-B added the release reference. No arity change was needed. The report is treated as resolved by the committed implementation in `7a0037b`. |
| `isUsable` rejecting otherwise valid mappings | Test fixture mismatch (with a hardening gap) | The test helper pinned the release **version** (`release-v1`) as `pinnedReleaseReference`, while the mapping's release **reference** was `release-1`. `MappingGovernance`/`EvidenceToFactMapping.usable` compare release references correctly; the fixture was wrong. Fixtures now pin `release-1`. `validatePin` was also hardened to check mapping id/version, context pin consistency, and release match. Applicability-scope enforcement was added. |
| Null `Optional` values causing NPEs | Production defect | Record `Optional` components were not null-coerced, and public null checks used `Objects.requireNonNull` (NPE). Link Optionals are coerced to empty; public construction/validation boundaries now throw `IllegalArgumentException`. Tests cover ACTIVE mappings with null `supersededBy`/`revokedAt` and DRAFT mappings with null approval/date. |

### Additional defects found during diagnosis and review

1. **FactResolver incompatibility**: the normalizer wrote the mapping version into `FactObservation.normalizerVersion` and always wrote an empty jurisdiction. `FactResolver` requires the normalizer version to equal the context normalizer version and a jurisdiction matching the assessment context. Fixed to use the context normalizer version and assessment jurisdiction; added `normalizedObservationsResolveThroughFactResolver`.
2. **Partial evidence could produce a fact**: one unusable observation alongside usable ones could still yield `SUCCESS`. Normalization now fails closed: any allowed observation that fails a requirement or conversion blocks the fact and suppresses normalized observations.
3. **Unrelated administrative mapping could create ambiguity**: mapping selection now prefers a mapping whose output dimension matches the evidence dimensions. If no mapping matches, the original candidates are retained and genuine ambiguity is still reported.
4. **Historical replay did not compare replay output with the original**: `HistoricalReplay` now compares the replayed results to the original results and returns `NOT_REPRODUCIBLE` on mismatch, in addition to checking mapping version and completeness.
5. **NPE vs IAE inconsistencies**: public constructors/records and replay entry points now use `IllegalArgumentException` for null required values instead of NPE where the API is a validation boundary.
6. **Invalid missing-release fixture**: the existing test expected a mapping with blank release identity to be constructible and merely unusable. The design requires explicit release identity, so the fixture now asserts construction rejection (`missingReleaseIdentityIsRejectedAtConstruction`). This is a test correction, not weakened validation.
7. **Applicability scope**: mappings are now usable only when their `applicabilityScope` equals the normalization context scope; a scope-mismatch test was added.

## Design decisions

- **Mapping lifecycle**: `DRAFT -> REVIEWED -> APPROVED -> ACTIVE`, with terminal `SUPERSEDED`/`REVOKED`/`RETIRED`/`INACTIVE`. Activation requires an approved lifecycle plus approval reference/date. Supersession and revocation are restricted to APPROVED/ACTIVE mappings and reject terminal states. `SUPERSEDED` and `REVOKED` records carry mandatory linkage/date fields.
- **Release and pinning**: `MappingRelease` carries a non-blank release reference and version. `AssessmentPin` binds mapping id/version and release reference/version. `validatePin` rejects mapping-id/version mismatches, context-pin mismatches, release mismatches, unavailable/revoked/superseded mappings, and mappings that fail governance. Normalization uses the context-pinned mapping version and release reference.
- **Determinism**: observations are sorted by id; reasons/sources/evidence/conflicts are sorted; mapping selection is deterministic; ambiguity is reported rather than arbitrarily choosing a winner. Duplicate evidence is preserved as separate normalized observations.
- **Fail-closed aggregation**: a fact is produced as `KNOWN` only when every allowed observation converts to `KNOWN` and all values agree. Mixed usable/unusable evidence does not produce a partial fact. Conflicts are represented as `CONFLICTING` with evidence preserved.
- **Safety**: `safeForFactResolution` is true only for `SUCCESS` with at least one KNOWN, verified, substantive observation. Non-substantive outputs, empty results, conflicts, and unverified results are not safe for substantive fact resolution.
- **FactResolver compatibility**: normalized observations carry the assessment jurisdiction, the normalizer version (not the mapping version), complete validity bounds from the evidence, and verification only from a required verified check. `NormalizedFactObservation` separately carries the mapping id/version.
- **Corrections/replay**: correction records and chains are immutable; replay recomputes with the pinned artifacts, compares to the original results, and returns COMPLETE only when the replay matches and every result is safe. Version substitution or output mismatch yields NOT_REPRODUCIBLE; partial safe gaps yield INCOMPLETE.
- **No arbitrary defaults or substitutions**: missing mapping/version/release pins are blocked; no mapping is silently substituted; no winning observation is selected when the design requires preserving conflicts. No production mappings or PM-KISAN rules were created or activated.

## Tests and build results

### Focused Stage 4E-B

`mvn -o -B -ntp -Dtest='EvidenceToFactNormalizerTest,MappingGovernanceTest,AssessmentPinTest,CorrectionChainTest,HistoricalReplayTest' test`

- **63 tests, 0 failures, 0 errors**
- `EvidenceToFactNormalizerTest`: 29 (including FactResolver compatibility, mixed-evidence fail-closed, pin mapping-id rejection, null Optional/approval coverage, scope mismatch)
- `MappingGovernanceTest`: 15
- `AssessmentPinTest`: 7
- `CorrectionChainTest`: 7
- `HistoricalReplayTest`: 5

### Non-integration backend suite / package build

`mvn -o -B -ntp package -Dtest='!BackendApplicationTests,!AuthControllerIntegrationTest,!FarmerProfileControllerIntegrationTest'`

- **141 tests, 0 failures, 0 errors**
- BUILD SUCCESS; `backend-0.0.1-SNAPSHOT.jar` produced.

### Full backend suite

`mvn -o -B -ntp test`

- **154 tests, 0 failures, 13 errors**
- All 13 errors are Spring context-load failures caused by `java.net.ConnectException` (PostgreSQL unavailable), across:
  - `BackendApplicationTests.contextLoads` — 1
  - `AuthControllerIntegrationTest` — 5
  - `FarmerProfileControllerIntegrationTest` — 7
- These are infrastructure-related, not assertion failures. All 141 non-integration tests pass.

### Other checks

- `git diff --check`: no whitespace errors; only CRLF normalization warnings for tracked Java/test files.
- No Stage 4D document or the handoff document is staged or committed.

## Independent review findings

| Review item | Status |
|---|---|
| Incorrect mapping lifecycle transitions | Fixed/verified: activation requires APPROVED + approval; supersession/revocation restricted to APPROVED/ACTIVE; terminal mappings rejected. |
| Acceptance of expired/unapproved mappings | Verified: effective period, approval date, availability, terminal links, and release/version pins are enforced. |
| Silent mapping/version substitution | Fixed/hardened: `validatePin` checks mapping id/version and context pins; normalizer reports AMBIGUOUS_MAPPING rather than choosing; no substitution. |
| Nondeterministic output | Verified: observation/reason/source/evidence/conflict sorting and deterministic mapping selection; duplicate evidence preserved. |
| Null vs absent ambiguity | Fixed: null Optional links coerced to empty; null required values rejected with IAE; empty Optional remains a valid explicit absence. |
| Mutable internal collections/exposed aliases | Verified: records copy lists into immutable lists; chains/context/replay results expose unmodifiable copies. |
| Incorrect N:1 aggregation | Verified: all observations must agree; otherwise conflict or fail-closed; no arbitrary winner. |
| Lost evidence lineage | Verified: source/evidence/conflict references and observation ids are retained; FactResolver compatibility test confirms resolution. |
| Mutation of historical results during correction | Verified: immutable records/chains; replay compares to original rather than mutating it. |
| Administrative/payment/technical observations creating substantive facts | Verified: output dimension drives safety; non-substantive outputs are not safe; mapping selection prefers matching output dimensions; no substantive facts from non-substantive outputs. |
| FactResolver regressions | Fixed and covered: jurisdiction, normalizer version, validity bounds, verification. |
| Weak/incomplete tests | Added 6 tests covering compatibility, mixed evidence, pin identity, null Optionals/approval, scope, and lifecycle fixtures. |
| Privacy leaks | No sensitive values are logged or added to results; existing privacy-preserving references/lineage are preserved. No production data or rules were introduced. |

## Files changed or created

Modified (5):

- `backend/src/main/java/.../normalization/EvidenceToFactMapping.java`
- `backend/src/main/java/.../normalization/EvidenceToFactNormalizer.java`
- `backend/src/main/java/.../normalization/NormalizationContext.java`
- `backend/src/main/java/.../normalization/NormalizationResult.java`
- `backend/src/test/java/.../normalization/EvidenceToFactNormalizerTest.java`

New Stage 4E-B main sources (10):

- `AssessmentPin.java`
- `CorrectionChain.java`
- `CorrectionRecord.java`
- `HistoricalReplay.java`
- `MappingGovernance.java`
- `MappingLifecycle.java`
- `MappingRelease.java`
- `PinValidationResult.java`
- `ReplayResult.java`
- `ReplayStatus.java`

New Stage 4E-B tests (4):

- `AssessmentPinTest.java`
- `CorrectionChainTest.java`
- `HistoricalReplayTest.java`
- `MappingGovernanceTest.java`

New report (1):

- `docs/member-3/M2_STAGE_4E_B_NORMALIZATION_GOVERNANCE_AND_REPRODUCIBILITY_REPORT.md`

The eight Stage 4D documents and `MEMBER_3_SESSION_HANDOFF.md` are preserved but deliberately not staged.

## Commit and push

Implementation commit: `7a0037b` — `feat(member-3): add normalization governance and reproducibility`.

That commit was pushed to `origin/feature/member-3-pm-kisan` from baseline `bedad93` and verified remotely. Report content was finalized in `cd82691`, a report-only commit with the same required message. If this report is corrected again, commit the correction with the same required message and push; do not amend or force-push the published commits. The commits contain only the intended Stage 4E-B source, test, and report files. The eight Stage 4D documents and `MEMBER_3_SESSION_HANDOFF.md` remain untracked and were not staged or committed.

## Remaining blockers and limitations

1. Docker/PostgreSQL integration verification is blocked in this environment. There is no Docker Desktop/container runtime (`docker.exe` or Podman), no PostgreSQL server or client binaries, no WSL2 distribution/integration, and no elevation; port 5432 is closed. Docker Desktop 4.103.0 is available via `winget` but was not installed or started. To finish verification: install/start Docker Desktop with WSL2 (or Hyper-V) and reboot if required; create a non-production `.env` from `.env.example` (do not commit it) with `DB_NAME=krishisaarthi`, `DB_USER=krishi_user`, a local `DB_PASSWORD`, and a 32+ character `JWT_SECRET`; run `docker compose up -d db`; wait for the `pg_isready` healthcheck; verify with `docker compose exec db pg_isready -U krishi_user -d krishisaarthi`; then run the three integration classes or full `mvn test` with the same `DB_*`/`JWT_SECRET` environment variables. Expected result: 154 tests, 0 failures, 0 errors. The compose service uses `pgvector/pgvector:pg17`, port 5432, and a named volume; migrations `V1`–`V4` create the schema and `V1` enables pgvector.
2. No production mappings, no activation of the 84 PM-KISAN rules, no Stage 4E-C, no Member 1 infrastructure integration, no Member 2 frontend work, and no pull requests were performed.
3. The main checkout remains on the unrelated `appmod/java-upgrade-20261228132901` branch with commit `6d270cd`; it was intentionally not used or modified. The Stage 4E-B work lives in the `feature/member-3-pm-kisan` worktree.
4. The report's test counts reflect the non-integration suite because the PostgreSQL integration contexts cannot start in this environment; this is a dependency limitation, not a code failure.

## Is Stage 4E-B genuinely complete?

Yes for the in-scope code, governance, reproducibility, correction/replay behavior, and non-integration verification. The implementation passes the focused suite, the full non-integration backend suite, and the package build. The only unverified portion is the PostgreSQL-dependent Spring integration suite, which is blocked by database availability rather than by Member 3 logic; the exact Docker/PostgreSQL setup steps are in Remaining blockers. Once the database is reachable, rerun the focused and full suites to confirm 154/0/0.