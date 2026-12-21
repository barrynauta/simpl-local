# Round 3 drafts after CM run 7 (19 Dec 2026)

Status: **proposed**, for Barry's review. Nothing here is loaded by the engine yet.

Run 7 (fresh, GOOD ENOUGH, 509 of 519 scenarios) left 5 failures and 2 security findings.
They are sorted over three layers, written in this order so each layer can point to the one above.

| Item | Global (any API) | Simpl specific | CM spec adaptation |
|---|---|---|---|
| F1, F3, F4 breaker | API-X05 | | D64 |
| S1 our key sent to the counter-party | SEC-X01 | SIMPL-S01 | D65 |
| S2 Provider signs unchecked claims | SEC-X02 | SIMPL-S02 | D66 |
| Spec gap 6, DID ids with dots | | SIMPL-S03 | D67 |
| F5 403 after 415 | already API-X01 | | none (build bug R-006) |
| F2 revocation scenario | | | none (test bug R-005) |

## Files

- `rules-extended-round3.json`: API-X05, SEC-X01, SEC-X02 (rules.json format). On approval they move to
  `guidelines/rules-extended-2026-12-19.json` or a new `guidelines/rules-extended-<date>.json`, which the engine loads.
- `rules-simpl-round3.json`: SIMPL-S01 to S03. Same format. The engine loads only `rules-extended-*.json`;
  on approval they go into a `guidelines/rules-extended-simpl-<date>.json`, or the loader gets a Simpl layer of its own (to decide).
- `cm-decisions-draft.json`: D64 to D67 for `components/contract-management/decisions/decisions.json`.
- Run findings R-005 to R-010 are recorded in `components/contract-management/validation/run-findings.json`.

## Open points for review

1. D64 (2): all 3 tries within ESTABLISHMENT_TIMEOUT, or a fixed deadline per retry?
2. D64 (3): 500 with the 'unavailable' detail (keeps D19 and D33) or 503 with Retry-After (API-X05 allows both)?
3. D67: the widened pattern `^[A-Za-z0-9:.%_-]{1,256}$` for participant ids.
4. Engine lesson from F5 (not a rule): the code writer's fix brief should say that a replaced decision is never a source; a check could flag a replaced decision id cited in build code comments.
5. The two security fixes need scenarios that run 7 did not have: the counter-party stub never receives an inbound key; a signed VC has no field outside D17.
