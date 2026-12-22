# DOME Marketplace Bridge: user stories and acceptance criteria (step 3)

Status: approved 22 Dec 2026; validation/approvals.json holds the approved version. Approver: product owner.

"People write" means human-dictated. The stories and their main criteria were drafted from the step 1 requirements and the step 2 architecture, not dictated; the product owner took them over on 22 Dec 2026 (S1). The corner criteria are added by AI, as the method foresees. One story per file, in the format checked by `check_criteria.py`.

Priorities follow the D1.3.1 roadmap: P1 is the search path (JELGAVA) and is the smallest useful build; P2 the onboarding path (KOPRIVNICA, LYON); P3 the publication path (MARIBOR, NITRA). The publication path depends on the onboarding path.

Stories DOME-7, DOME-8 and DOME-9 change neighbour components (Query Mapper Adapter, Catalogue Client Application, Schema Manager). The factory run is for the Bridge alone first: take DOME-1 to DOME-6 and DOME-10 to DOME-19, and use DOME-7 to DOME-9 as the neighbour contracts and stub behaviour (S3). The first cycle builds the P1 stories of the Bridge (DOME-1 to DOME-6) and compares the result with the sprint 6 build (S4). DOME-20 to DOME-23 are screens of the Governance Authority UI, owner the GA UI team (V6).

| Story | Title | Kind | Priority | Release (D131 roadmap) | Criteria (main / corner) |
|---|---|---|---|---|---|
| [DOME-1](DOME-1.md) | Federation Manager lists the declared DOME environments | API | P1 | JELGAVA | 2 / 2 |
| [DOME-2](DOME-2.md) | Federation Manager enables DOME discovery for the data space | API | P1 | JELGAVA | 4 / 6 |
| [DOME-3](DOME-3.md) | Federation Manager views the DOME discovery configuration | API | P1 | JELGAVA | 2 / 3 |
| [DOME-4](DOME-4.md) | Federation Manager changes the DOME environment of the discovery configuration | API | P1 | JELGAVA | 2 / 2 |
| [DOME-5](DOME-5.md) | Federation Manager removes the DOME discovery configuration | API | P1 | JELGAVA | 3 / 4 |
| [DOME-6](DOME-6.md) | Query Mapper Adapter searches the DOME Marketplace through the Bridge | API | P1 | JELGAVA | 9 / 17 |
| [DOME-7](DOME-7.md) | Consumer search includes the DOME Marketplace as a search scope | API | P1 | JELGAVA | 8 / 12 |
| [DOME-8](DOME-8.md) | Consumer selects the DOME Marketplace scope and sees where each result comes from | UI | P1 | JELGAVA | 5 / 5 |
| [DOME-9](DOME-9.md) | Schema Manager keeps the DOME search schema as its own schema type | API | P1 | JELGAVA | 2 / 3 |
| [DOME-10](DOME-10.md) | Federation Manager requests the onboarding of the data space into DOME | API | P2 | KOPRIVNICA, LYON | 3 / 12 |
| [DOME-11](DOME-11.md) | Federation Manager records the onboarding decision of DOME | API | P2 | KOPRIVNICA, LYON | 6 / 7 |
| [DOME-12](DOME-12.md) | Federation Manager configures the publication connection with DOME | API | P2 | KOPRIVNICA, LYON | 4 / 13 |
| [DOME-13](DOME-13.md) | Federation Manager updates the onboarding profile | API | P2 | KOPRIVNICA, LYON | 4 / 15 |
| [DOME-14](DOME-14.md) | Federation Manager deactivates the onboarding of the data space | API | P2 | KOPRIVNICA, LYON | 3 / 16 |
| [DOME-15](DOME-15.md) | Governance Authority AI services publish an AI service as a DOME offering | API | P3 | MARIBOR, NITRA | 5 / 28 |
| [DOME-16](DOME-16.md) | Governance Authority AI services align a DOME offering with a new version | API | P3 | MARIBOR, NITRA | 3 / 12 |
| [DOME-17](DOME-17.md) | Governance Authority AI services withdraw a DOME offering | API | P3 | MARIBOR, NITRA | 2 / 13 |
| [DOME-18](DOME-18.md) | Federation Manager withdraws a pending onboarding request | API | P2 | KOPRIVNICA, LYON | 3 / 5 |
| [DOME-19](DOME-19.md) | Federation Manager prepares the answer to a clarification request of DOME | API | P2 | KOPRIVNICA, LYON | 2 / 5 |
| [DOME-20](DOME-20.md) | Federation Manager manages the DOME discovery configuration on screen | UI | P2 | KOPRIVNICA, LYON | 4 / 2 |
| [DOME-21](DOME-21.md) | Federation Manager handles the DOME onboarding on screen | UI | P2 | KOPRIVNICA, LYON | 6 / 2 |
| [DOME-22](DOME-22.md) | Federation Manager changes the DOME profile of the data space on screen | UI | P2 | KOPRIVNICA, LYON | 3 / 2 |
| [DOME-23](DOME-23.md) | Federation Manager deactivates the DOME onboarding on screen | UI | P2 | KOPRIVNICA, LYON | 4 / 2 |

Total: 23 stories, 277 criteria.

Open questions: [QUESTIONS.md](QUESTIONS.md).
