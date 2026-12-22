## Findings for the specification (scenarios kept as written)

1. DOME-16/AC7 expects `invalidState` for a PUT while DEACTIVATING on a PUBLISHED record. D21 says POST and
   PUT answer `notOnboarded` unless CONNECTED. Both fit only if the record is already WITHDRAWING.
   Until the owner answers, the step definition accepts either type for this criterion (no create or patch at DOME).
2. DOME-4/AC1 and AC2 name an environment `production`. The stack declares `sandbox` and `notoken` only. The
   suite uses `notoken` as the second environment; with both on one stub the base URL check is weak.
3. DOME-10/AC1, DOME-11, DOME-13, DOME-18 give literal onboarding versions. D24 says versions only go up, so
   the suite reads them as relative to the version after the GIVEN.
4. DOME-10/AC10 (422 unknownEnvironment) only holds when no open onboarding exists: D23 puts 409 before 422.
   It runs before the first onboarding.
5. The "within 250 / 380 seconds" bounds are replaced by the D22 bounds from the deployment values, plus slack.
6. DOME-6/AC6, AC18: the circuit is read as "5 failed attempts in a row" (V23, D9).

## Assumptions and open questions on the environment

1. Both stubs are WireMock with its admin API (build.yaml). E3 names admin calls but no API for them.
2. The OpenBao dev root token is not in the build profile.
3. E8 names no stack command for other quick-search values. The suite calls `stack.sh quick-search a,b`.
4. E7 is done with `docker restart` of the Bridge; no stack command is needed.
5. No setting exists for a deployment without DOME environments (DOME-1/AC4).
6. The expiry check uses `dome-tests-short` and waits 39 s (5 s lifetime, 30 s skew of D3).
7. A connection error to DOME is made with a WireMock fault mapping.
8. Container logs hold the audit entries as JSON lines with logger name `audit` (D25).
9. D25 does not say if the second audit entry keeps the correlationId; it is matched by action and target.
10. No regression register was in the input.

## Stories outside `ids.json`

DOME-7 to DOME-9 and DOME-20 to DOME-23 have specified features but no ids in `ids.json`. They are copied
unchanged, tagged `@wip` (DOME-20 to 23 also `@ui @manual`) and never run: neighbour components and the GA UI are
not in this build (build.yaml scope). Their steps have placeholder definitions in
`features/steps/zz_unautomated.py`.

## UI scenarios (step 60): all manual

Reason for all of them: the build has no user interface. `build.yaml` says `ui: none` and "no browser steps
(no UI in this build)"; `technology-stack.yaml` says `frontend: none`. The screens belong to the Governance
Authority UI and the Catalogue Client Application. No browser steps were written: there is no page to run or
check them against. `./run.sh ui` reports these scenarios as skipped. Skipped means not verified.

| Scenarios | Count | Screens |
|---|---|---|
| DOME-20 AC1 to AC6 | 6 | SC2, D2 |
| DOME-21 AC1 to AC8 | 8 | SC3, D3 |
| DOME-22 AC1 to AC5 | 5 | SC4 |
| DOME-23 AC1 to AC6 | 6 | SC3, D4 |
| Accessibility, `features/ui_a11y.feature` (`@a11y`) | 4 | SC1 to SC4 |

Accessibility result: no axe check was run, so WCAG 2.1 AA is neither shown nor disproved.

DOME-8 (SC1, D1) also has screen criteria. Its scenarios are `@wip` without `@ui` and were left as they are.

Questions to answer before these can be automated, once a UI is in a build (the UX texts give the labels):

1. At which URL do the Governance Authority UI and the Catalogue Client Application run in the test stack?
2. How does a test user sign in, and which user has the Consumer role?
