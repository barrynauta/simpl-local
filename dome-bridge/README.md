# Simpl-Open DOME Marketplace Bridge: a process through the seven steps

Prepared for a SAIL run with the `spec-lifecycle` skill. One folder per step; people approve each step before the next starts. The journal is in [JOURNAL.md](JOURNAL.md); decisions that change more than one step go in [DECISIONS.md](DECISIONS.md), architecture decision records in [adr](adr/0001-offering-concurrency.md). The approved baseline is [STANDARDS.md](STANDARDS.md), with the stack in [technology-stack-dome-bridge.yaml](technology-stack-dome-bridge.yaml).

| Folder | Step | Who writes | Approver | Status | Counts |
|---|---|---|---|---|---|
| [01-requirements](01-requirements/REQUIREMENTS.md) | 1 Requirements | drafted from public sources; fourteen requirements taken over as dictation on 21 Dec 2026 | business owner | approved 21 Dec 2026, re-approved 22 Dec 2026 after round 1 of step 2 (Barry, business owner) | 27 requirements, 12 process steps, 15 questions (all answered), 4 with other owners |
| [02-architecture](02-architecture/ARCHITECTURE.md) | 2 Architecture | AI drafts against patterns and API rules | architect | approved 22 Dec 2026 (Barry, architect), re-approved 22 Dec 2026 after A20 to A22 of the factory gate | 10 components, 3 state models, 10 interfaces, 12 decisions, 24 operations in 3 OpenAPI files, a [data model](02-architecture/CDM.md), 22 questions (all answered), 2 with other owners |
| [03-stories](03-stories/README.md) | 3 User stories and acceptance criteria | drafted, taken over by the product owner on 22 Dec 2026; corner criteria by AI | product owner | approved 22 Dec 2026 (Barry, product owner), re-approved 22 Dec 2026 after A20 to A22 of the factory gate | 23 stories, 282 criteria, 7 questions (all answered) |
| [04-ux-ui](04-ux-ui/SCREENS.md) | 4 UX and UI | AI and the designer together | designer | approved 22 Dec 2026 (Barry, designer), re-approved 22 Dec 2026 after A20 to A22 (no change to step 4) | 4 screens and 4 dialogs, 163 texts, 17 questions (all answered) |
| 05-code | 5 Code | AI (factory step 50) | gates (operator) | not started | |
| 06-testing | 6 Testing | AI (factory steps 40, 45, 60, 70) | gates (operator) | not started | |
| 07-documentation | 7 Documentation | AI (factory step 80) | document owner | not started | |

Counts were made by script on 22 Dec 2026; run `scripts/counts.py` of the skill to refresh them.

## Before the factory run

1. ~~Answer Q0.~~ Done 21 Dec 2026: the business owner took over the fourteen internal requirements as dictation, so the run is held at data level 1 (STD-15).
2. ~~Decide the blockers for the publication path.~~ Done 21 Dec 2026: Q1 mapping in the Bridge (DOME publication schema in the Schema Manager, DOME-R15), Q2 Governance Authority only (O1 stays open with the owner of the AI services functional description).
3. **Run the loop of steps 1 to 3** of the skill: `check_files.py`, `check_ids.py`, `check_criteria.py`, then two reviewer lenses per step, the verifier, the approvers, the carrier.
4. **Freeze the stack** (A8): take the versions and the migration tool from the upstream Bridge repository into `guidelines/technology-stack-dome-bridge.yaml` of the factory project.
5. **Neighbour contracts** for the run (S3): the published contracts of the Query Mapper Adapter and the Schema Manager, and a TMF620 v4 stub of DOME with seed offerings, in `specs/reference/published/` and `specs/reference/seed/`.
6. **Hand over** with `agents/handover-05-06.md`: component `dome-bridge`, P1 stories first, then `./factory all-checks dome-bridge`, the gate, and `./factory run dome-bridge run1 --dry-run`.
7. **Compare with upstream:** run the same sealed suite against the sprint 6 build of the Bridge (S4). Where its API contract departs from the Belgif guidelines (API-06, API-24, API-46), that is a bug to record, not to copy (A10).

## Sources

Public: Simpl-Open business processes BP02F, BP02G, BP06 v2.0 and SA12 on code.europa.eu (foundations/business-processes); the community preview webinar of 28 Oct 2026. Internal: SC3 D1.3.1 v0.3 (8 Dec 2026), the SC-3 sprint 6 review (18 Dec 2026), the RI-DOME-02 review (23 Nov 2026). No names of people, no correspondence and no contract positions are in the step files.
