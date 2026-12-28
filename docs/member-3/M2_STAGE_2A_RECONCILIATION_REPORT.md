# M2 Stage 2A — Reconciliation Report

## 1. Starting state and protection

- Original workspace: C:\Users\Sarthak Walunj\Desktop\krishiSarthi
- Original branch: feature/member-3-pm-kisan
- Original local HEAD: 089ad5741eae268c9e4d6c71b015d7221b6b791e
- Fetched remote feature HEAD: 19bc892e0c2969652c7684370ce3cf22dbf92ac1
- Fetched remote develop HEAD: c080f49eccc8469200fa00ebbc86a772a1bbf812
- Verified backup: C:\Users\Sarthak Walunj\Desktop\krishiSarthi-pre-integration-20261227-141500
- Backup verification: 337 files and 37,792,868 bytes in both source and copy; six selected SHA-256 checks passed. The backup contains the original .git data, tracked work, untracked research and design files, evaluator files and tests.

The original worktree was not switched, reset, stashed or overwritten. Phase 2 research and Phase 3 design documents remain in the original workspace and backup. They were not copied to the recovery branch because their status as a shared baseline has not been confirmed.

## 2. Recovery branch and shared changes

- Recovery branch: recovery/member-3-m2-stage2a
- Starting point: fetched remote feature HEAD 19bc892e0c2969652c7684370ce3cf22dbf92ac1
- Develop merge commit: 0c8ddbd4ad86286a6708489af155bf0339595999
- Merge parents: 19bc892e0c2969652c7684370ce3cf22dbf92ac1 and c080f49eccc8469200fa00ebbc86a772a1bbf812
- The merge preview found no conflicts. The merge brought in the three develop-side commits, including shared authentication/farmer, common API/exception and conversation changes. No shared files were manually replaced.

The original local feature/member-3-pm-kisan worktree still contains its original uncommitted work and untracked file collisions with the evaluator paths. It was intentionally left untouched. Once the recovery branch is committed and validated, its commits can advance the remote feature branch by fast-forward; no rebase or force-push is needed.

## 3. Remote evaluator file comparison

All 17 evaluator paths were compared individually between the original local worktree and fetched remote feature tip. The files were byte-identical before reconciliation. The existing Stage 2 report and local behavioral test described corrections that the source did not yet contain, so source inspection and tests determined the disposition.

| Disposition | Files |
|---|---|
| Corrected after review | AssessmentContext.java, EvaluationResult.java, EvaluationStatus.java, FactObservation.java, FactResolver.java, ResolvedFact.java, RuleEvaluator.java, RuleEvaluatorEngine.java, RuleEvaluatorRegistry.java, RuleRelease.java |
| Retained unchanged after review | ApplicabilityDecision.java, ApplicabilityStatus.java, EvaluationDecision.java, RuleEvaluation.java, RuleReleaseRegistry.java, RuleSelection.java, RuleSelectionService.java |

The 17 remote evaluator commits remain in the branch ancestry. No remote commit was deleted, rewritten or force-replaced.

The corrected implementation:

- Requires a release that matches the selected canonical rule, its reviewed definition version, approval reference, evaluator identity/version and explicit required-fact mapping.
- Keeps all 84 catalogue entries in draft, non-executable state. No production evaluator or release is registered.
- Requires explicit effective-period boundaries and prevents use before approval.
- Resolves only declared substantive facts. Future, expired, incomplete, unverified, jurisdiction-mismatched, normalizer-mismatched and non-substantive observations cannot become supporting evidence.
- Preserves competing current observation, evidence and source references for manual review.
- Calls an eligible evaluator once per selected rule and converts evaluator failures into blocked results.
- Keeps rule-level decisions separate and has no five-outcome aggregation operation.

## 4. Stage 1 and documentation preservation

The recovery branch includes the selected uncommitted Stage 1 domain/governance changes, their tests and Stage 1 report. It also includes the Stage 2 evaluator test and updated Stage 2 report. Only those Member 3 code and report files were transferred. No Phase 2/3 research, PDFs, database configuration or other teammate-owned changes were copied from the original worktree.

PR #5 was not merged, closed, recreated or modified. Its current status could not be checked because GitHub CLI gh is not installed in the environment.

## 5. Validation

Commands were run from backend using the repository Maven wrapper distribution (Maven 3.10.2, offline mode):

- Focused tests: mvn.cmd -o -B -ntp -Dtest=DomainFoundationTest,RuleCatalogueTest,StageOneDomainTest,RuleGovernanceTest,RuleEvaluatorEngineTest test — 29 tests passed, 0 failures, 0 errors, 0 skipped.
- Full backend suite: mvn.cmd -o -B -ntp test — 42 tests, 0 assertion failures, 13 errors. The 13 errors are application-context failures in authentication, farmer and application context tests because PostgreSQL at localhost:5432 refused the connection.
- Package build: mvn.cmd -o -B -ntp -DskipTests package — BUILD SUCCESS.
- PostgreSQL probe: unavailable at 127.0.0.1:5432.
- git diff --check: passed for the integrated source changes; the final documentation commit is also checked before commit.

## 6. Git and submission status

The Stage 1 commit is 6745c00f851c4188f4e84ba3c551d96c607c6783 (feat(member-3): harden PM-KISAN domain and governance). The Stage 2 commit is 66564fa7b9d2ceb0470fc1eda8efb3b6515abf35 (feat(member-3): complete deterministic rule evaluation framework). This reconciliation report is the final documentation-only commit. The remote feature and develop references were refreshed after the code commits; remote feature remained 19bc892e0c2969652c7684370ce3cf22dbf92ac1 and is an ancestor of the recovery branch. Only the Member 3 feature branch is an authorized push target. No PR action is part of this work.

## 7. Decision

M2 Stage 2 — PARTIALLY COMPLETE (FRAMEWORK LEVEL). The individual-rule framework, focused tests and package build pass. The full backend integration suite remains partially unverified because PostgreSQL is unavailable. No production PM-KISAN rule is executable. Do not begin Stage 3 aggregation from this result.