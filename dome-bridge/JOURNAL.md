# DOME Marketplace Bridge: journal

Started 19 Dec 2026. Operator: architect (DG Connect, Simpl-Open). Approvers: business owner (step 1), architect (step 2), product owner (step 3), designer (step 4), operator at the factory gates (steps 5 and 6), document owner (step 7).

One entry per event, newest last. Entries are never rewritten; a correction is a new entry.

## Steps 1 to 3 drafted (19 Dec 2026)

- Drafted from sources, not dictated: 26 requirements (DOME-R01 to DOME-R26, 12 public, 14 internal), 12 process steps (BP-DOME.01 to BP-DOME.12).
- Step 2: 8 components, 3 state models, 9 interfaces, 12 decisions (AD-01 to AD-12), OpenAPI draft with 15 operations.
- Step 3: 17 stories (DOME-1 to DOME-17), 91 criteria (53 main, 38 corner).
- Questions: Q0 to Q12 and O1 to O3 (step 1), A1 to A9 (step 2), S1 to S4 and C1 to C3 (step 3).
- Checks: local format and id checks passed (see the delivery note); the skill scripts are still to run.

## 19 Dec 2026: unpacked on the Mac, checks made to pass

- The 30 files came from three KB inbox notes (the chat was not linked to the Mac) and were unpacked by script.
- lifecycle.yaml used its own keys (ids, coverage exceptions as a list), so the scripts ran on their defaults; converted to the template keys (prefixes, question_letters, coverage_exceptions as a map).
- check_ids found 28 response codes without a criterion and getSearchScopes traced as a Bridge operation. Added four P1 corner criteria (401 on PUT and DELETE discovery configuration and on searchDome, 403 on GET discovery configuration: DOME-2 AC7, DOME-3 AC4, DOME-5 AC7, DOME-6 AC11); 401 and 403 are generic codes under the one security rule; the other P2 and P3 codes are coverage exceptions until those stories are elaborated. DOME-7 now traces the search scopes to I4 (Query Mapper Adapter).
- Stack corrected to the upstream Bridge (develop 82703c7, 18 Dec 2026): Spring Boot 4.1.3, Java 25, Camel 4.22.3, JDBC with Liquibase (proposed answer to A8).
- All four checks pass: 26 requirements, 12 process steps, 12 decisions, 9 interfaces, 15 operations, 17 stories, 95 criteria (53 main, 42 corner).

## 21 Dec 2026

- Business owner answers: Q0 yes (fourteen requirements dictated, Class column updated), Q1 mapping in the Bridge, Q2 Governance Authority only. Publication path unblocked; questions Q3 to Q12 and the step approvals still open.
- Business owner answers Q3 to Q12: all as proposed; Q6 and Q11 provisional for the architect. Q6 changed to 5 seconds per call: stack timeoutMs 5000, DOME-6 AC4 now 5 seconds and 12 seconds for the degraded answer, C2 text follows. Q5 checked against the published BP02F: mapping holds, issue keys corrected from SIMPL3- to SIMPL-, step ids cited, clarification loop of BP02F.02 raised as Q13.
- Q13 answered as proposed: clarification requested carried through steps 1 to 3 (D2); Q1 logged as D1. Step 1 has no open questions left.
