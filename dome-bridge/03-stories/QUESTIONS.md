# DOME Marketplace Bridge: open questions (step 3)

Id letters: Q requirements, A architecture, S stories, C criteria, U UX and UI, V validation round, O open with another owner.

| # | Question | Proposed answer | Why | Level | Affects | Approver |
|---|---|---|---|---|---|---|
| S1 | The stories and main criteria were drafted, not dictated. Does the product owner take them over? | Yes, after one read; changes go in this table. | The method needs the product owner's word on main criteria. | story | DOME-1 to DOME-19 | |
| S2 | The Schema Manager operations for the DOME schema types are not specified anywhere. | The schema team gives the operations; until then DOME-9 states behaviour with proposed status codes, and the factory treats them as a neighbour stub. | Schema Management card in D131 names the change, not the contract. | contract | DOME-9, I7 | |
| S3 | Is the factory run for the Bridge alone, or for the Bridge with its three neighbour changes? | The Bridge alone first (DOME-1 to 6, 10 to 19), with the Query Mapper Adapter, Schema Manager and DOME as stubs from published contracts and seed data; the neighbour stories go to their own components. | One component per run is how SAIL works; neighbour contracts keep the interface checks honest. | design | sources.yaml, build.yaml | |
| S4 | Are the P1 stories enough for a first build, given the sprint 6 build already covers DOME-1 to DOME-5? | Yes: run P1 as the first cycle and compare with the sprint 6 build on the same suite (SAIL "compare with upstream"). | Gives a direct reading of the factory against the contractor build. | design | DOME-1 to DOME-6 | |
| C1 | The problem types of the Query Mapper Adapter (unknownScope, scopeNotAvailable) are invented here. | Use them as proposals; the catalogue team confirms or renames them. | The sprint 6 review shows an undefined scope returns an error, without its type. | contract | DOME-7 | |
| C2 | DOME-6 AC4 allows 12 seconds for the degraded answer (5 seconds, 1 retry, margin). Is that the bar? | Yes: DOME-R25 states 12 seconds since V7 (provisional); the number follows Q6 and the architect's confirmation. | Testable bound from the proposed limits. | nfr | DOME-6 | |
| C3 | DOME-15 AC4 expects 4 attempts (first try plus 3 retries). | Accept, following Q11. | Q11 proposes 3 retries. | nfr | DOME-15 | |

## Validation round 1 (V1)

From `validation/01-r1/VERIFIED.md`. Each row is a kept finding that needs a choice; plain corrections are listed in VERIFIED.md and carried after approval of the round.

| # | Finding | Proposed answer | Why | Level | Affects | Approver |
|---|---|---|---|---|---|---|
| V1 | K9 (CON-2): DOME-13 allows a profile update in APPROVED and CONNECTED; state model 3.2 allows it in Connected only; BP-DOME.09 says "onboarding not active". | CONNECTED only: change DOME-13 and add a 409 criterion for APPROVED; align BP-DOME.09. | The profile in DOME is meaningful once the connection exists; one rule for the builder. Architect and product owner decide. | story | DOME-13, 3.2, BP-DOME.09 | Barry, 21 Dec 2026: as proposed |
