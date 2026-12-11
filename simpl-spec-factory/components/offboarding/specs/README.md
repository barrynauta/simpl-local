# Input specs: Offboarding

Frozen input set for Offboarding run 2, prepared **2026-12-06** from commit `9c56a293` (run 1 used the set of 2026-12-05 from `e9fc2ce7`, in git history) of the simpl-local repository (branch `offboarding`, folder `simpl-offboarding/`): the approved steps 1 to 5 of the off-boarding experiment, with the validation decisions and the assumed IAA answers carried in. The specs are local files, not Jira or GitLab, so `collect_specs.py` did not run: every file was taken with `git show 9c56a293:<path>`, and its sha256 is in `SOURCES.json`. Do not refresh in place: a new copy is a new, dated input set. Run journal: `../RUN-JOURNAL.md`.

Update of **2026-12-09** for run 6, from commit `1dce17ec`: `requirements/REQUIREMENTS.md` and `functional/bp-ob-offboarding/README.md` only. The requirements now hold every rule in one place and the business process README the flow only; no rule changed in content (rules that were notes or README text became part of OB-R01, R04, R07, R12, R13 and R16). Other files unchanged.

## What is here

| Folder | Content | Source (under simpl-offboarding/ at 9c56a293) |
|---|---|---|
| `stories/` | OFFB-1 to OFFB-31, 358 criteria (171 main, 187 corner). Each file is the step 4 file unchanged: the step 3 story plus its criteria (the step 12 parser reads this markup since engine bba3ff1). | `04-acceptance-criteria/OFFB-n.md` |
| `api/offboarding-be/` | `offboarding-v1.yaml`: the component's own contract (6 operations) | `02-architecture/openapi/` |
| `api/identity-provider/`, `api/catalogue/`, `api/contract-manager/` | the decided changes to the neighbours (Tier 1 and Tier 2 changes of the Identity Provider, the Catalogue count and refusals, the Contract Manager check): 16 operations, built here as stubs (decision D102) | `02-architecture/openapi/` |
| `asyncapi/` | `offboarding-v1.yaml`: the EmailNotification the service publishes | `02-architecture/asyncapi/` |
| `functional/bp-ob-offboarding/` | BP-OB: README with steps BP-OB.01 to BP-OB.09, the ArchiMate model and two figures | `01-requirements/business-process/` (without `views.py`) |
| `requirements/` | REQUIREMENTS.md, OB-R01 to OB-R17, the only place for the rules | `01-requirements/` |
| `architecture/` | ARCHITECTURE.md (states, sequences, interfaces I1 to I15, mechanisms, AD-01 to AD-25, known limits), QUESTIONS.md (F, V, A1 to A42, O1 to O11 with the assumed answers), ADR-001 (`adr/`), dynamic views | `02-architecture/` (without `dynamic_views.py`) |
| `ux/` | SCREENS, NAVIGATION, PATTERNS, TEXTS, QUESTIONS (U1 to U24), `texts.json` (159 texts), 24 wireframes | `05-ux-ui/` (without `wireframes.py`) |
| `questions/` | the answered questions S1 to S12 and C1 to C33, the step 3 and step 4 READMEs, the 11 validation decisions and VERIFIED.md (majors M, minors m) that the specs cite | `03-user-stories/`, `04-acceptance-criteria/`, `validation/` |
| `reference/published/` | published contracts reused unchanged, for the stubs: `identityprovider-tier1-v2.yaml` (credential list and change, I5, I6), `usersroles-tier1-v2.yaml` (I13), `notification-asyncapi-v1.yaml` (I12) | public GitLab `simpl/simpl-open/security/access-control-and-trust/supporting-security-services/common/iaa-common`, module `simpl-api-iaa`, commit `0139dc2` (2026-12-01) |

## Built and stubbed (decision D102)

| Part | Stories | In this build |
|---|---|---|
| Offboarding service (offboarding-be, new) | OFFB-1 to OFFB-12, OFFB-25, OFFB-26 | built |
| Participant list UI (stands in for the Identity Provider frontend) | OFFB-18, OFFB-19, OFFB-20, OFFB-27 | built (screens SC1, SC2, dialogs D1, D2) |
| Identity Provider | OFFB-13 to OFFB-17 | WireMock stub that follows these stories |
| Catalogue | OFFB-21, OFFB-22 | WireMock stub |
| Contract Manager and its enabler | OFFB-23, OFFB-24, OFFB-30 | WireMock https stub per agent host |
| Onboarding | OFFB-28 | WireMock stub (shape: decision D105) |
| Users and Roles | OFFB-29 | WireMock stub |
| Keycloak, Kafka, PostgreSQL | none | the real products in containers (E101, E104, E105) |

OFFB-31 (connector enabler) is not built either (D117). The criteria of the stubbed stories, OFFB-31, OFFB-1/AC4 (the GA Tier 2 gateway) and the 12 criteria the specs record as not verifiable black box leave the live count of the build (D102, D117, D118): 210 live criteria of 358.

## Not included, on purpose

- The generator scripts of steps 1, 2 and 5 (`views.py`, `dynamic_views.py`, `wireframes.py`): they draw the figures, they are not specs.
- `simpl-offboarding/JOURNAL.md` and the reviewers' raw findings (`validation/TR.md` and the others): history, not input. VERIFIED.md and DECISIONS.md are in, because the specs cite their ids.
- Any upstream code: off-boarding has none; the neighbours' code is not input.
