# M2 Stage 2B — Final Verification

## 1. Scope

This was a verification-only pass over the recovery worktree, remote feature branch, existing Stage 1/2 implementation and reports. No implementation, eligibility logic, dependencies, project configuration or database settings were changed. M2 Stage 3 was not started.

## 2. Git and remote verification

- Recovery worktree: C:\Users\Sarthak Walunj\Desktop\krishiSarthi-recovery-m2-stage2a
- Branch: recovery/member-3-m2-stage2a
- Local HEAD: 6a71f5fc24c71f1ddff6e738801470f07c0eab76
- origin/feature/member-3-pm-kisan: 6a71f5fc24c71f1ddff6e738801470f07c0eab76
- origin/develop: c080f49eccc8469200fa00ebbc86a772a1bbf812
- Recovery and remote feature are identical; git rev-list --left-right --count reports 0 0. The post-push fetch found no additional remote commits.
- The recovery worktree was clean before this report was created. This report is the only uncommitted/untracked change from this verification.

The required Member 3 commits are in the recovery branch ancestry:

| Commit | Purpose |
|---|---|
| 6745c00f851c4188f4e84ba3c551d96c607c6783 | M2 Stage 1 domain and governance |
| 66564fa7b9d2ceb0470fc1eda8efb3b6515abf35 | M2 Stage 2 evaluator framework |
| 6a71f5fc24c71f1ddff6e738801470f07c0eab76 | Stage 2A reconciliation report |

Develop merge 0c8ddbd4ad86286a6708489af155bf0339595999 is present with parents 19bc892e0c2969652c7684370ce3cf22dbf92ac1 and c080f49eccc8469200fa00ebbc86a772a1bbf812. It carries the three develop-side commits for the shared backend work. The remote feature history contains the recovery commits and retains the 17 evaluator commits that preceded the merge. No commits are missing, no independent remote commits appeared after the pushed HEAD, and the Member 3 commits after the merge touch PM-KISAN code, tests and Member 3 documentation only.

PR #5 remains open, targets develop and is not merged. Its head is feature/member-3-pm-kisan at 6a71f5fc24c71f1ddff6e738801470f07c0eab76. It was checked through a read-only GitHub API request and was not modified during this verification. The original workspace and backup were not modified.

## 3. Resolved report discrepancies

### Remote HEAD

The verified current remote feature HEAD is 6a71f5fc24c71f1ddff6e738801470f07c0eab76. The earlier detailed Stage 2A report recorded 19bc892e0c2969652c7684370ce3cf22dbf92ac1 as the remote feature tip during its pre-push check. That was a historical pre-push value; the later fast-forward push advanced the branch to 6a71f5fc24c71f1ddff6e738801470f07c0eab76.

### Full backend test count

The actual Surefire XML reports show:

| Test class | Tests | Passed | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|---:|
| AuthControllerIntegrationTest | 5 | 0 | 0 | 5 | 0 |
| BackendApplicationTests | 1 | 0 | 0 | 1 | 0 |
| FarmerProfileControllerIntegrationTest | 7 | 0 | 0 | 7 | 0 |
| DomainFoundationTest | 6 | 6 | 0 | 0 | 0 |
| StageOneDomainTest | 6 | 6 | 0 | 0 | 0 |
| RuleEvaluatorEngineTest | 10 | 10 | 0 | 0 | 0 |
| RuleCatalogueTest | 5 | 5 | 0 | 0 | 0 |
| RuleGovernanceTest | 2 | 2 | 0 | 0 | 0 |
| Total | 42 | 29 | 0 | 13 | 0 |

The 41-test figure was from the earlier full-suite run before the additional release-period and historical-approval test was added. The current full-suite XML has 42 tests. The focused suite contains 29 tests and passed.

### Java runtime

- java -version: Java 26.0.1, Oracle Corporation, build 26.0.1+8-34.
- mvnw.cmd -version: Apache Maven 3.10.2; Maven Wrapper 3.3.4; Maven runtime Java 26.0.1 at C:\Program Files\Java\jdk-26.0.1.
- A standalone system mvn command is not installed/on PATH; the repository wrapper distribution was used.
- backend/pom.xml sets java.version to 21. The runtime used for testing/build was Java 26.0.1; Java 21.0.8 in an earlier report is not the runtime used for these final runs.

## 4. Focused tests and package build

The requested focused command passed:

mvn.cmd -o -B -ntp -Dtest=DomainFoundationTest,RuleCatalogueTest,StageOneDomainTest,RuleGovernanceTest,RuleEvaluatorEngineTest test

Surefire reports for those five classes confirm 29 tests, 0 failures, 0 errors and 0 skipped.

The requested package command passed:

mvn.cmd -o -B -ntp -DskipTests package

Maven reported BUILD SUCCESS. The compiler reported current classes up to date on this verification invocation; no source was changed to obtain the result. No compiler errors or new project-source warnings were reported. The earlier compile emitted a Lombok/sun.misc.Unsafe deprecation warning from the dependency/toolchain path, not a PM-KISAN source warning.

## 5. PostgreSQL integration limitation

The configured URL is jdbc:postgresql://localhost:5432/krishisaarthi. A direct TCP probe to 127.0.0.1:5432 was refused with: “No connection could be made because the target machine actively refused it.”

The 13 full-suite errors are application-context errors: 5 in AuthControllerIntegrationTest, 7 in FarmerProfileControllerIntegrationTest and 1 in BackendApplicationTests. Surefire/XML traces show the PostgreSQL connection refusal. These are not PM-KISAN evaluator assertion failures. No database service, credential or datasource setting was changed.

## 6. M2 Stage 1/2 scope verification

- RuleCatalogue constructs all 84 master entries with RuleGovernance.draft(). RuleCatalogueTest and RuleEvaluatorEngineTest verify their unique IDs, draft lifecycle and non-executable state.
- No RuleEvaluator implementation, RuleRelease instance or production release registration exists in the PM-KISAN main source tree. Test releases and evaluators are isolated under tests.
- The evaluator has no aggregation API and does not reference EligibilityOutcome. It returns per-rule statuses only.
- The evaluator contract test verifies one invocation for each eligible request and stable repeat results.
- FactResolver requires an observation recorded by the assessment cutoff; complete validity boundaries covering the assessment date; matching jurisdiction and normalizer; known state and verification. Unverified, future, stale, expired, incomplete and context-mismatched observations do not become supporting evidence.
- Non-substantive rule dimensions are marked not executable, and non-substantive observations are excluded from fact resolution. Administrative, payment and technical data cannot independently produce eligibility decisions.
- The change list after the develop merge contains PM-KISAN domain, rule and evaluator files, their tests, and Member 3 reports. No PM-KISAN controller, API, repository, migration, persistence or frontend work was added.
- Stage 1 and Stage 2 reports retain the limitation that no production rule has a reviewed fact mapping, evaluator and approved release. No unsupported PM-KISAN rule interpretation was introduced in this verification.

## 7. Decision

PASS WITH LIMITATIONS — READY FOR M2 STAGE 3.

The recovery branch is clean and matches the remote feature branch; required commits and develop ancestry are present; the focused tests and package build pass; and the evaluator scope checks pass. The 13 PostgreSQL-dependent application-context errors remain an environment limitation and are not evaluator failures. No Stage 3 work was performed.