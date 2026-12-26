# M1 PM-KISAN Rule Traceability Matrix

The rows map Phase 2 master and original IDs to the source locator and the implementation index. The locator keys resolve in `backend/src/main/resources/pmkisan/sources.tsv`. Each index row is loaded as `RuleDefinition` by `RuleCatalogue`. Line numbers refer to `backend/src/main/resources/pmkisan/rules.tsv`.

Coverage for every row is `RuleCatalogueTest.everyDefinitionHasInputsAndResolvableSourceMetadata` and `cataloguePreservesAllMasterAndOriginalIds`. Additional boundary assertions are in `preservesSensitiveBoundariesAndHistoricalLimitations`. These tests cover metadata, not legal evaluation. All rows have draft metadata status.

The local research catalogue and source matrix were untracked and absent from the audited remote branch. The source registry preserves their limitations. Shared publication and review remain pending.

| Master ID | Original ID | Source locator | Index line | Status |
|---|---|---|---:|---|
| PMK-MASTER-001 | PMK-DEF-001 | A-S1 §3, PDF p. 2. | 2 | Draft metadata |
| PMK-MASTER-002 | PMK-DEF-002 | A-S1 §§3, 5.1, 6.3, PDF pp. 2–3, 6–7. | 3 | Draft metadata |
| PMK-MASTER-003 | PMK-ELIG-001 | A-S1 §§1–2, PDF p. 2. | 4 | Draft metadata |
| PMK-MASTER-004 | PMK-ELIG-002 | A-S1 §§1–2, PDF p. 2. | 5 | Draft metadata |
| PMK-MASTER-005 | PMK-ELIG-003 | A-S1 §§5.1, 5.5–5.6, PDF pp. 3, 5–6. | 6 | Draft metadata |
| PMK-MASTER-006 | PMK-EXCL-001 | A-S1 §4.1(a), PDF p. 2. | 7 | Draft metadata |
| PMK-MASTER-007 | PMK-EXCL-002 | A-S1 §4.1(b)(i), PDF p. 2. | 8 | Draft metadata |
| PMK-MASTER-008 | PMK-EXCL-003 | A-S1 §4.1(b)(ii), PDF p. 2. | 9 | Draft metadata |
| PMK-MASTER-009 | PMK-EXCL-004 | A-S1 §4.1(b)(iii), PDF pp. 2–3. | 10 | Draft metadata |
| PMK-MASTER-010 | PMK-EXCL-005 | A-S1 §4.1(b)(iv), PDF p. 3. | 11 | Draft metadata |
| PMK-MASTER-011 | PMK-EXCL-006 | A-S1 §4.1(b)(v), PDF p. 3. | 12 | Draft metadata |
| PMK-MASTER-012 | PMK-EXCL-007 | A-S1 §4.1(b)(vi), PDF p. 3. | 13 | Draft metadata |
| PMK-MASTER-013 | PMK-EXCL-008 | A-S1 §4.1(c), PDF p. 3. | 14 | Draft metadata |
| PMK-MASTER-014 | PMK-EXC-001 | A-S1 §§5.2–5.3, PDF p. 3. | 15 | Draft metadata |
| PMK-MASTER-015 | PMK-EXC-002 | A-S1 §5.3.1, PDF pp. 3–4. | 16 | Draft metadata |
| PMK-MASTER-016 | PMK-EXC-003 | A-S1 §5.3, PDF p. 3. | 17 | Draft metadata |
| PMK-MASTER-017 | PMK-EXC-004 | A-S1 §5.3, PDF p. 3. | 18 | Draft metadata |
| PMK-MASTER-018 | PMK-EXC-005 | A-S1 §5.3.3(i), PDF p. 4. | 19 | Draft metadata |
| PMK-MASTER-019 | PMK-EXC-006 | A-S1 §5.3.3(ii), PDF p. 4. | 20 | Draft metadata |
| PMK-MASTER-020 | PMK-EXC-007 | A-S1 §5.3.4(ii), PDF p. 4. | 21 | Draft metadata |
| PMK-MASTER-021 | PMK-EXC-008 | A-S1 §5.5, PDF p. 5. | 22 | Draft metadata |
| PMK-MASTER-022 | PMK-EXC-009 | A-S1 §§5.5.1–5.6, PDF pp. 5–6. | 23 | Draft metadata |
| PMK-MASTER-023 | PMK-EXC-010 | A-S1 §5.3.4(iii), PDF p. 4. | 24 | Draft metadata |
| PMK-MASTER-024 | PMK-DATE-001 | A-S1 §5.2, PDF p. 3. | 25 | Draft metadata |
| PMK-MASTER-025 | PMK-DATE-002 | A-S1 §5.3, PDF p. 3. | 26 | Draft metadata |
| PMK-MASTER-026 | PMK-DATE-003 | A-S1 §5.3, PDF p. 3. | 27 | Draft metadata |
| PMK-MASTER-027 | PMK-DATE-004 | A-S1 §5.3.3, PDF p. 4. | 28 | Draft metadata |
| PMK-MASTER-028 | PMK-ADMIN-001 | B-S1 §§9.4 and 9.1; PDF pp. 8–9; B-S4 Q22, PDF p. 5. | 29 | Draft metadata |
| PMK-MASTER-029 | PMK-ADMIN-002 | B-S7 §6, PDF p. 2. | 30 | Draft metadata |
| PMK-MASTER-030 | PMK-ADMIN-003 | B-S8, live portal, accessed 26 Dec 2026; no PDF page. | 31 | Draft metadata |
| PMK-MASTER-031 | PMK-ADMIN-004 | B-S9 grievance/registration pages, accessed 26 Dec 2026; non-paginated. | 32 | Draft metadata |
| PMK-MASTER-032 | PMK-ADMIN-005 | B-S1 §7.2, PDF p. 7; B-S7 §§3–5, PDF pp. 1–2; Batch E Q342, PDF pp. 641–643. | 33 | Draft metadata |
| PMK-MASTER-033 | PMK-VERIFY-001 | B-S1 §§6.1, 6.3, PDF pp. 6–7; B-S4 Q19, PDF p. 5. | 34 | Draft metadata |
| PMK-MASTER-034 | PMK-VERIFY-002 | B-S1 §6.2, PDF p. 6; B-S2 PDF p. 3. | 35 | Draft metadata |
| PMK-MASTER-035 | PMK-VERIFY-003 | B-S1 §5.1, PDF p. 3; B-S4 Q20, PDF p. 5. | 36 | Draft metadata |
| PMK-MASTER-036 | PMK-VERIFY-004 | B-S6 §§1–3, PDF pp. 1–2. | 37 | Draft metadata |
| PMK-MASTER-037 | PMK-VERIFY-005 | B-S5 PDF pp. 1–2; B-S2 PDF pp. 5–6; B-S8, accessed 26 Dec 2026. | 38 | Draft metadata |
| PMK-MASTER-038 | PMK-VERIFY-006 | B-S1 §§9.3, 9.6, PDF pp. 8–9; B-S4 Q34, pp. 5–6; B-S6 pp. 1–2. | 39 | Draft metadata |
| PMK-MASTER-039 | PMK-VERIFY-007 | B-S8, live portal, accessed 26 Dec 2026; no PDF page. | 40 | Draft metadata |
| PMK-MASTER-040 | PMK-RECORD-001 | B-S1 §§9.3–9.5, PDF pp. 8–9; B-S2 PDF p. 3. | 41 | Draft metadata |
| PMK-MASTER-041 | PMK-RECORD-002 | B-S1 §§6.1, 9.1, 9.4, 9.6, PDF pp. 6–9. | 42 | Draft metadata |
| PMK-MASTER-042 | PMK-RECORD-003 | B-S1 §§9.5–9.6, PDF pp. 8–9; B-S7 §3, PDF p. 1; B-S8. | 43 | Draft metadata |
| PMK-MASTER-043 | PMK-RECORD-004 | B-S1 §§5.3, 6.3–6.4, 11, PDF pp. 4, 6–7, 12. | 44 | Draft metadata |
| PMK-MASTER-044 | PMK-RECORD-005 | B-S1 §5.3.4(iii), PDF p. 4 (printed folio 4); A PMK-EXC-010. | 45 | Draft metadata |
| PMK-MASTER-045 | PMK-AUTH-001 | B-S1 §§6.1, 9.1, PDF pp. 6, 8. | 46 | Draft metadata |
| PMK-MASTER-046 | PMK-AUTH-002 | B-S1 §§9.2, 9.6, PDF pp. 8–9. | 47 | Draft metadata |
| PMK-MASTER-047 | PMK-AUTH-003 | B-S1 §9.6, PDF p. 9; B-S4 Q22, PDF p. 5. | 48 | Draft metadata |
| PMK-MASTER-048 | PMK-AUTH-004 | B-S4 Q34, PDF pp. 5–6; B-S1 §9.6, PDF p. 9. | 49 | Draft metadata |
| PMK-MASTER-049 | PMK-AUTH-005 | B-S1 §7.2, PDF p. 7; B-S7 §§3–5, PDF pp. 1–2. | 50 | Draft metadata |
| PMK-MASTER-050 | PMK-FUND-001 | C-S4 portal home, accessed 26 Dec 2026; no PDF page. | 51 | Draft metadata |
| PMK-MASTER-051 | PMK-FUND-002 | C-S1 §§2.1–2.5, PDF p. 1. | 52 | Draft metadata |
| PMK-MASTER-052 | PMK-FUND-003 | C-S5 Q35, PDF pp. 6–7. | 53 | Draft metadata |
| PMK-MASTER-053 | PMK-PAY-001 | C-S1 §§2.1–2.5, PDF p. 1. | 54 | Draft metadata |
| PMK-MASTER-054 | PMK-PAY-002 | C-S1 §§2.6–2.11, PDF p. 2; Annexure 2, PDF p. 5. | 55 | Draft metadata |
| PMK-MASTER-055 | PMK-PAY-003 | C-S1 §§3.1–3.4, PDF p. 2. | 56 | Draft metadata |
| PMK-MASTER-056 | PMK-PAY-004 | C-S1 §§2.8, 3.4–3.7, PDF pp. 2–3. | 57 | Draft metadata |
| PMK-MASTER-057 | PMK-PAY-005 | C-S1 §§3.8–3.10, PDF p. 3. | 58 | Draft metadata |
| PMK-MASTER-058 | PMK-FAIL-001 | C-S3 Annexure 2, printed folios 67–68; PDF page index not established. | 59 | Draft metadata |
| PMK-MASTER-059 | PMK-FAIL-002 | C-S3 Annexure 2, printed folios 67–68; PDF index not established. | 60 | Draft metadata |
| PMK-MASTER-060 | PMK-FAIL-003 | C-S1 §4, PDF p. 3. | 61 | Draft metadata |
| PMK-MASTER-061 | PMK-FAIL-004 | C-S3 Annexure 2, printed folio 68; PDF index not established. | 62 | Draft metadata |
| PMK-MASTER-062 | PMK-REFUND-001 | C-S2, PDF p. 1. | 63 | Draft metadata |
| PMK-MASTER-063 | PMK-REFUND-002 | C-S2, PDF p. 2. | 64 | Draft metadata |
| PMK-MASTER-064 | PMK-REFUND-003 | C-S3 Annexure 3, printed folios 70–72; PDF index not established. | 65 | Draft metadata |
| PMK-MASTER-065 | PMK-REFUND-004 | C-S3 Annexure 3, printed folios 72–73; PDF index not established. | 66 | Draft metadata |
| PMK-MASTER-066 | PMK-REFUND-005 | C-S3 Annexure 3, printed folios 72–73; PDF index not established. | 67 | Draft metadata |
| PMK-MASTER-067 | PMK-RECON-001 | C-S1 §§2–3.7, PDF pp. 1–3. | 68 | Draft metadata |
| PMK-MASTER-068 | PMK-RECON-002 | C-S1 §§3.8–3.10, PDF p. 3. | 69 | Draft metadata |
| PMK-MASTER-069 | PMK-RECON-003 | C-S1 §5.1, PDF p. 3. | 70 | Draft metadata |
| PMK-MASTER-070 | PMK-RECON-004 | C-S4 Beneficiary Status page, accessed 26 Dec 2026; non-paginated. | 71 | Draft metadata |
| PMK-MASTER-071 | PMK-NPCI-001 | D-S2 §1, PDF p. 5 (printed p. 4). | 72 | Draft metadata |
| PMK-MASTER-072 | PMK-NPCI-002 | D-S2 §1, PDF pp. 5–6 (printed pp. 4–5). | 73 | Draft metadata |
| PMK-MASTER-073 | PMK-APBS-001 | D-S2 §1, PDF p. 5 (printed p. 4). | 74 | Draft metadata |
| PMK-MASTER-074 | PMK-APBS-002 | D-S2 §§10–11, PDF pp. 13–16 (printed pp. 12–15). | 75 | Draft metadata |
| PMK-MASTER-075 | PMK-MAP-001 | D-S2 §1, PDF pp. 5–7 (printed pp. 4–6). | 76 | Draft metadata |
| PMK-MASTER-076 | PMK-MAP-002 | D-S2 §§1–2, PDF pp. 6–9; D-S3 clauses 4.3–4.6, PDF pp. 3–4 (printed p. 4). | 77 | Draft metadata |
| PMK-MASTER-077 | PMK-MAP-003 | D-S2 §1, §§2, 7–8, PDF pp. 7–8, 12–13; D-S3 clauses 4.1–4.4, PDF pp. 3–4. | 78 | Draft metadata |
| PMK-MASTER-078 | PMK-MAP-004 | D-S2 §§3, 6, PDF pp. 9–10, 12 (printed pp. 8–9, 11). | 79 | Draft metadata |
| PMK-MASTER-079 | PMK-NPCI-FAIL-001 | D-S2 §§6, 12, PDF pp. 12–13, 17–18 (printed pp. 11–12, 16–17). | 80 | Draft metadata |
| PMK-MASTER-080 | PMK-NPCI-FAIL-002 | D-S2 §12, PDF pp. 17–18 (printed pp. 16–17). | 81 | Draft metadata |
| PMK-MASTER-081 | PMK-NPCI-FAIL-003 | D-S2 §12, PDF pp. 17–18 (printed pp. 16–17). | 82 | Draft metadata |
| PMK-MASTER-082 | PMK-NPCI-RES-001 | D-S2 §1, PDF pp. 6–7 (printed pp. 5–6). | 83 | Draft metadata |
| PMK-MASTER-083 | PMK-NPCI-RES-002 | D-S2 §12, PDF p. 18 (printed p. 17). | 84 | Draft metadata |
| PMK-MASTER-084 | PMK-NPCI-RES-003 | D-S2 §§11, 13, PDF pp. 15–16, 19 (printed pp. 14–15, 18). | 85 | Draft metadata |
