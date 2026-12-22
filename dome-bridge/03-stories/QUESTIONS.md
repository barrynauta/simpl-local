# DOME Marketplace Bridge: open questions (step 3)

Id letters: Q requirements, A architecture, S stories, C criteria, U UX and UI, V validation round, O open with another owner.

| # | Question | Proposed answer | Why | Level | Affects | Approver |
|---|---|---|---|---|---|---|
| S1 | The stories and main criteria were drafted, not dictated. Does the product owner take them over? | Yes, after one read; changes go in this table. | The method needs the product owner's word on main criteria. | story | DOME-1 to DOME-19 | Barry, 22 Dec 2026: yes to all |
| S2 | The Schema Manager operations for the DOME schema types are not specified anywhere. | The schema team gives the operations; until then DOME-9 states behaviour with proposed status codes, and the factory treats them as a neighbour stub. | Schema Management card in D131 names the change, not the contract. | contract | DOME-9, I7 | Barry, 22 Dec 2026: yes to all |
| S3 | Is the factory run for the Bridge alone, or for the Bridge with its three neighbour changes? | The Bridge alone first (DOME-1 to 6, 10 to 19), with the Query Mapper Adapter, Schema Manager and DOME as stubs from published contracts and seed data; the neighbour stories go to their own components. | One component per run is how SAIL works; neighbour contracts keep the interface checks honest. | design | sources.yaml, build.yaml | Barry, 22 Dec 2026: yes to all |
| S4 | Are the P1 stories enough for a first build, given the sprint 6 build already covers DOME-1 to DOME-5? | Yes: run P1 as the first cycle and compare with the sprint 6 build on the same suite (SAIL "compare with upstream"). | Gives a direct reading of the factory against the contractor build. | design | DOME-1 to DOME-6 | Barry, 22 Dec 2026: yes to all |
| C1 | The problem types of the Query Mapper Adapter (unknownScope, scopeNotAvailable) are invented here. | Use them as proposals; the catalogue team confirms or renames them. | The sprint 6 review shows an undefined scope returns an error, without its type. | contract | DOME-7 | Barry, 22 Dec 2026: yes to all |
| C2 | DOME-6 AC4 bounds the degraded answer of the Bridge at 10.5 seconds (5 seconds, 1 retry, margin). Is that the bar? | Yes: 10.5 seconds for the Bridge, under the 11 second wait of the adapter; the 12 seconds of DOME-R25 stays for the whole search. The limits of Q6 are confirmed (step 2, V31). *Updated 22 Dec 2026: V8.* | Testable bound from the confirmed limits. | nfr | DOME-6 | Barry, 22 Dec 2026: yes to all |
| C3 | DOME-15 AC4 expects 4 attempts (first try plus 3 retries). | Accept, following Q11. | Q11 proposes 3 retries. | nfr | DOME-15 | Barry, 22 Dec 2026: yes to all |

## Validation round 1 (V1)

From `validation/01-r1/VERIFIED.md`. Each row is a kept finding that needs a choice; plain corrections are listed in VERIFIED.md and carried after approval of the round.

| # | Finding | Proposed answer | Why | Level | Affects | Approver |
|---|---|---|---|---|---|---|
| V1 | K9 (CON-2): DOME-13 allows a profile update in APPROVED and CONNECTED; state model 3.2 allows it in Connected only; BP-DOME.09 says "onboarding not active". | CONNECTED only: change DOME-13 and add a 409 criterion for APPROVED; align BP-DOME.09. | The profile in DOME is meaningful once the connection exists; one rule for the builder. Architect and product owner decide. | story | DOME-13, 3.2, BP-DOME.09 | Barry, 21 Dec 2026: as proposed |

## Validation round 1 of step 3 (V2 to V8)

From `validation/03-r1/VERIFIED.md`. Each row is a kept finding that needs a choice; plain corrections are listed in VERIFIED.md and carried after approval of the round.

| # | Finding | Proposed answer | Why | Level | Affects | Approver |
|---|---|---|---|---|---|---|
| V2 | K6 (TST-6): no criterion says what happens when DOME refuses the credentials, or the secret is missing or unreadable, at publication, alignment or withdrawal. | FAILED, failureReason names the credentials, attempts 1, no retry (a rejection under V21 of step 2); a missing or unreadable secret gives the same, with no call to DOME. Add one criterion per operation. | With no token endpoint (O5) this is the main failure path of the publication connection. | story | DOME-15, DOME-16, DOME-17 | Barry, 22 Dec 2026: yes |
| V3 | K13 (TST-13): audit criteria exist only for three operations, all with a success result, and the result of an asynchronous action is not defined. | One outline criterion over every changing operation with result success, one with result failure. An asynchronous action writes "accepted" at the request and a second entry with the final result when the work ends. | DOME-R23 covers every configuration change and every publication action. | story | DOME-2 to DOME-5, DOME-10 to DOME-19 | Barry, 22 Dec 2026: yes |
| V4 | K14 (TST-14): no 403 criterion for alignOffering, withdrawOffering, recordOnboardingDecision, patchOnboardingProfile, recordProfileDecision and getOnboarding. | Add a 403 criterion for each, asserting that nothing changed (a Federation Manager token on align and withdraw); then remove 401 and 403 from api.generic_codes in lifecycle.yaml once every story names them. | A missing role check in the Bridge passes today; lifecycle.yaml already plans this removal. | story | DOME-11, DOME-13, DOME-16, DOME-17, lifecycle.yaml | Barry, 22 Dec 2026: yes |
| V5 | K15 (TST-15): eleven response codes are still coverage exceptions "to add when the story is elaborated", and patchOnboardingProfile 400 has no criterion although the check calls its exception not needed. | Add the criteria now and remove the exceptions: the stories are elaborated. Give patchOnboardingProfile 400 its own criterion. | The P2 and P3 stories go to approval with step 3; adding later means a new approval. | story | DOME-10 to DOME-16, lifecycle.yaml | Barry, 22 Dec 2026: yes |
| V6 | K18 (TST-18): the GA UI is a modified component, but no story covers its screens. | Add GA UI stories at P2, owner GA UI team: discovery configuration; onboarding with the prepared request, correction and withdrawal to send; profile change; deactivation. Their texts in step 4. | BP-DOME.01, .02 and .06 to .10 are done by the Federation Manager on screens; V14 of step 2 added the component for that reason. | story | README, new stories | Barry, 22 Dec 2026: yes |
| V7 | K25 (TST-25): the part of DOME-R22 "not exposed outside the Governance Authority agent" has no criterion and no exception. | Record a coverage exception: checked in factory step 70 (the sub-chart renders no ingress for the Bridge), as for DOME-R24 and DOME-R26. | It is a deployment property, not an API behaviour. | nfr | lifecycle.yaml, DOME-R22 | Barry, 22 Dec 2026: yes |
| V8 | K26 (CON-1): DOME-6/AC4 allows 12 seconds, but the adapter gives up after 11, so a Bridge answering in 11.5 seconds passes AC4 while the Consumer sees ERROR, not DEGRADED. | Bound DOME-6/AC4 at 10.5 seconds; the 12 seconds stays for the whole search (DOME-R25, DOME-7/AC12). This changes the answer to C2. | V13 of step 2 set the 11 second wait after C2 was written. | nfr | DOME-6/AC4, C2 | Barry, 22 Dec 2026: yes |

## Validation round 1 of step 4 (V9)

From `validation/04-r1/VERIFIED.md`. Each row is a kept finding that needs a choice; plain corrections are listed in VERIFIED.md and carried after approval of the round.

| # | Finding | Proposed answer | Why | Level | Affects | Approver |
|---|---|---|---|---|---|---|
| V9 | K19 (CON-8): the header of 03-stories/README.md still says "Status: draft for approval", although step 3 was approved on 22 Dec 2026. | Set it to "Status: approved 22 Dec 2026; validation/approvals.json holds the approved version. Approver: product owner.", as in step 1, and refresh the approval record. | A builder reads the header first; steps 1 and 2 already carry their approval. | story | 03-stories/README.md, validation/approvals.json | Barry, 22 Dec 2026: accept all |
