# DOME Marketplace Bridge (spec factory component)

Steps 5 and 6 (code and testing) of the `dome-bridge` process (`../../../dome-bridge/`), through the spec factory. Input: steps 1 to 4, approved 22 Dec 2026, at simpl-local 68e3aea9. Journal: `RUN-JOURNAL.md`. State and commands: `dome-bridge/05-code/HANDOVER.md`.

State on 22 Dec 2026: input frozen, script checks done, gate of step 30 **not passed** (no reviews and no decisions yet). No build run.

## What the build makes (proposed, for the operator)

| Built | Stubbed or left out |
|---|---|
| The Bridge: DOME-1 to DOME-6 (P1), DOME-10 to DOME-19 (P2, P3) | Query Mapper Adapter (DOME-7): not in the stack, tests use its service account |
| | Schema Manager (DOME-9): stub |
| | DOME: TMF620 stub |
| | Catalogue Client Application (DOME-8) and GA UI (DOME-20 to DOME-23): no UI |

## Files

| File | What |
|---|---|
| `sources.yaml`, `specs/` | step 10: the frozen input set, SOURCES.json with sha256 per file |
| `inventory/` | step 12a: inventory by script (links and review are step 12b, not run) |
| `validation/` | script checks of steps 20a to 23a, spec feedback report |
| `decisions/` | gate of step 30 |
| `build.yaml` | draft build profile |
