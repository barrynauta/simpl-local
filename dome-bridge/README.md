# Simpl-Open DOME Marketplace Bridge: a process through the seven steps

Prepared for a SAIL run with the `spec-lifecycle` skill. One folder per step; people approve each step before the next starts. The journal is in [JOURNAL.md](JOURNAL.md); decisions that change more than one step go in [DECISIONS.md](DECISIONS.md). The approved baseline is [STANDARDS.md](STANDARDS.md), with the stack in [technology-stack-dome-bridge.yaml](technology-stack-dome-bridge.yaml).

| Folder | Step | Who writes | Approver | Status | Counts |
|---|---|---|---|---|---|
| [01-requirements](01-requirements/REQUIREMENTS.md) | 1 Requirements | drafted from sources, to be confirmed as dictation | business owner | draft | 26 requirements, 12 process steps, 13 questions, 3 with other owners |
| [02-architecture](02-architecture/ARCHITECTURE.md) | 2 Architecture | AI drafts against patterns and API rules | architect | draft | 8 components, 3 state models, 9 interfaces, 12 decisions, 15 operations, 9 questions |
| [03-stories](03-stories/README.md) | 3 User stories and acceptance criteria | drafted, to be confirmed by the product owner; corner criteria by AI | product owner | draft | 17 stories, 95 criteria, 7 questions |
| 04-ux-ui | 4 UX and UI | AI and the designer together | designer | not started | DOME scope control, origin label, unavailable notice (DOME-8); GA screens for discovery and onboarding |
| 05-code | 5 Code | AI (factory step 50) | gates (operator) | not started | |
| 06-testing | 6 Testing | AI (factory steps 40, 45, 60, 70) | gates (operator) | not started | |
| 07-documentation | 7 Documentation | AI (factory step 80) | document owner | not started | |

Counts were made by script on 19 Dec 2026; run `scripts/counts.py` of the skill to refresh them.

## Before the factory run

1. **Answer Q0.** Fourteen requirements rest on internal sources (D1.3.1, the sprint 6 review, the RI-DOME-02 review). Until the business owner takes them over as dictation, the input set is data level 2: Claude with a corporate account or a local model only, no Ollama Cloud (STD-15).
2. **Decide the blockers for the publication path:** Q1 (mapping in the Bridge or conformity at the source) and Q2 (who publishes). The search path (P1) does not depend on them.
3. **Run the loop of steps 1 to 3** of the skill: `check_files.py`, `check_ids.py`, `check_criteria.py`, then two reviewer lenses per step, the verifier, the approvers, the carrier.
4. **Freeze the stack** (A8): take the versions and the migration tool from the upstream Bridge repository into `guidelines/technology-stack-dome-bridge.yaml` of the factory project.
5. **Neighbour contracts** for the run (S3): the published contracts of the Query Mapper Adapter and the Schema Manager, and a TMF620 v4 stub of DOME with seed offerings, in `specs/reference/published/` and `specs/reference/seed/`.
6. **Hand over** with `agents/handover-05-06.md`: component `dome-bridge`, P1 stories first, then `./factory all-checks dome-bridge`, the gate, and `./factory run dome-bridge run1 --dry-run`.
7. **Compare with upstream:** run the same sealed suite against the sprint 6 build of the Bridge (S4).

## Sources

Public: Simpl-Open business processes BP02F, BP02G, BP06 v2.0 and SA12 on code.europa.eu (foundations/business-processes); the community preview webinar of 28 Oct 2026. Internal: SC3 D1.3.1 v0.3 (8 Dec 2026), the SC-3 sprint 6 review (18 Dec 2026), the RI-DOME-02 review (23 Nov 2026). No names of people, no correspondence and no contract positions are in the step files.
