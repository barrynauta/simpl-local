# Acceptance criteria review: offboarding (step 20b)

Proportionate review, done in the main session (RUN-JOURNAL.md, steps 20 to 23). Steps 1 to 5 were already validated by eight independent reviewers (simpl-offboarding/validation/: 172 findings, 59 problems, all fixed or decided in two rounds, VERIFIED.md and DECISIONS.md). This step does not repeat that work. It asks one question: what does a factory build of one component still need that the validated specs do not say? Findings already settled in the validation are cited, not re-decided.

## Summary

14 findings: 1 blocker, 9 major, 4 minor. Findings in `ac-findings.json`.

| Id | Severity | Check | In short |
|---|---|---|---|
| F-001 | blocker | AC-C06 | 123 criteria are about neighbours or the gateway: which stories does the build implement? |
| F-002 | major | AC-C03 | How a test observes a neighbour's state when the neighbour is a stub |
| F-003 | major | AC-C02 | Which durations are configuration; 3 working days cannot be waited for |
| F-004 | major | AC-C03 | How tests cause a crashed instance or an unavailable Kafka |
| F-005 | major | AC-C03 | The 403 alert lives in central monitoring |
| F-006 | major | AC-C05 | The UI changes a frontend the input does not show (U1 open) |
| F-007 | major | AC-C05 | Contract Manager stub: active negotiation while C1 is open |
| F-011 | major | AC-C05 | Expired agreements while C2 is open |
| F-012 | major | AC-C05 | Catalogue count by issuer or claim while O3 is open |
| F-013 | minor | AC-C05 | Negotiations through the adapter (O4): behind the stub |
| F-014 | major | AC-C05 | Agents without the active contract check (O5) |
| F-008 | minor | AC-C05 | Criteria on the assumed IAA answers: settled, cited |
| F-009 | minor | AC-C04 | 20a triage: no real gap |
| F-010 | major | AC-C04 | No stated source order when two sources still differ |

The open owner points O3, O4, O5, C1, C2 and U1 each have a finding (F-012, F-013, F-014, F-007, F-011, F-006), so step 30 can take the design's stated default as a provisional decision.

## Blocker

F-001: the 30 stories span eight components (03-user-stories README, "Stories per component"). The factory builds one component with stubs for its neighbours. Question: which stories are built and how do the others take part? Decided in D102.

## 20a triage in numbers

19 pointers (AC-W01 6, AC-W03 6, AC-S05 3, AC-W05 2, AC-S04 2, AC-S10 1) and 1 info. 0 real: see F-009. Two AC-W05 hits point at real points that F-003 and F-005 carry.

## Cross-cutting questions (AC-C07)

The order of checks (D5 of the Onboarding API, cited by AD-15 and OFFB-3), dependencies down or slow (OFFB-7, C5 to C7, M6), content negotiation (406 and 415 criteria in OFFB-3, OFFB-11), formats of credentials (M2) and limits (V1, reason 20 to 2000) are settled in the specs. One cross-cutting gap is new and is an API finding: how a credentialId is derived from a public key (P-001).
