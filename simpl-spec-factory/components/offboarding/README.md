# Offboarding (spec factory component)

Step 6 (code) of the off-boarding experiment (`../../../simpl-offboarding/`), through the spec factory. Run 2 input: steps 1 to 5 at simpl-local 9c56a293 (6 Dec 2026, the answers to run 1 carried; run 1 used e9fc2ce7). Steps 10 to 30 are redone for run 2 and the gate passes (`decisions/gate.md`): 40 decisions, 210 live criteria of 358. Journal: `RUN-JOURNAL.md`.

## What the build makes (decision D102)

| Built | Stubbed (the stories drive the stub behaviour) |
|---|---|
| Offboarding service offboarding-be: OFFB-1 to OFFB-12, OFFB-25, OFFB-26 | Identity Provider: OFFB-13 to OFFB-17 |
| UI in place of the Identity Provider frontend participant list (SC1, SC2, D1, D2): OFFB-18, OFFB-19, OFFB-20, OFFB-27 | Catalogue: OFFB-21, OFFB-22 |
| | Contract Manager and enabler: OFFB-23, OFFB-24, OFFB-30 |
| | Onboarding: OFFB-28; Users and Roles: OFFB-29 |

Keycloak, PostgreSQL and Kafka run as the real products. 199 of the 322 criteria are live for the build; the other 123 (stubbed stories and OFFB-1/AC4) are retired from its count by D102.

## Files

| File | What |
|---|---|
| `sources.yaml`, `specs/` | step 10: the frozen input set, SOURCES.json with sha256 per file |
| `inventory/` | step 12: inventory (script), links and review |
| `validation/` | steps 20 to 23 (script checks and a short review per step), step 29 spec feedback |
| `decisions/` | step 30: 33 decisions (D101 to D115, E101 to E110, Q101 to Q108), glossary, gate |
| `build.yaml` | the build profile for run 1, with cheaper models for some agent steps |
| `fuzz-known.yaml` | known fuzz failures: none yet |

Start the build run with `./factory run offboarding run2` from `simpl-spec-factory/`.
