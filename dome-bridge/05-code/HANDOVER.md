# DOME Marketplace Bridge: handover to the factory (steps 5 and 6)

Date: 22 Dec 2026. State: **stopped at the gate of step 30. Gate NOT passed. No build run.**

## What was handed over

| Item | Value |
|---|---|
| Input | steps 1 to 4, approved 22 Dec 2026, simpl-local 68e3aea9 (origin/main), folder `dome-bridge/` |
| Component | `simpl-spec-factory/components/dome-bridge/` |
| Files | 96 in `specs/`, sha256 per file in `specs/SOURCES.json` |
| Engine | 65ac08a (project.yaml pins 849fd2a) |
| Project change | `project.yaml`: story key `DOME`, component `dome-bridge` |

## Check results

| Check | Result |
|---|---|
| gherkin.py --check | 23 stories, 277 scenarios, 0 errors: PASS |
| check_criteria.py | 277 criteria, 0 errors, 0 warnings: PASS |
| check_files.py | 0 errors, 0 warnings: PASS |
| 12a inventory | 16 Bridge stories, 217 criteria, 24 operations, 12 process steps |
| 20a criteria | 10 pointers |
| 21a API | 12 findings in 78 places (36 of them a parser gap, see RUN-JOURNAL.md) |
| 22a process | 16 (no story linked to the process before step 12b) |
| 23a domain | 3 |
| 30b gate | **NOT PASSED** |

Gate (`components/dome-bridge/decisions/gate.md`): 0 decisions, so it cannot pass. Blockers open 0 (no reviews yet). AI risk passed: minimal, data level 1, Anthropic API, with the recorded account exception.

## Review agents for the orchestrator

Each is a separate agent. Briefs are in the engine, `pipeline/`. Run in this order.

| Order | Step | Brief or command | Writes |
|---|---|---|---|
| 1 | 10a input scan (script) | `./factory check_input dome-bridge` | `validation/input-scan.json` |
| 2 | 10b input scan, local model | `10-input-scan.md` | findings for the gate |
| 3 | 12b inventory review and links | `12-spec-inventory.md` | `inventory/links.json`, `inventory-review.md` |
| 4 | all-checks again (script) | `./factory all-checks dome-bridge` | the checks with links |
| 5 | 20b criteria | `20-validate-acs.md` | `validation/ac-findings.json` |
| 5 | 21b API | `21-validate-api.md` | `validation/api-findings.json` |
| 5 | 22b process | `22-validate-bp.md` | `validation/bp-findings.json` |
| 5 | 23b domain and glossary | `23-validate-domain.md` | `validation/domain-findings.json`, `glossary.md` |
| 6 | 29 spec feedback | `29-spec-feedback.md` | report for the spec owners |
| 7 | 30a decisions | `30-decisions.md` | `decisions/` |

A decision that changes the meaning of an approved step goes back to that step's QUESTIONS.md.

## Proposed decisions for the operator

| # | Proposal | Note |
|---|---|---|
| H1 | Build DOME-1 to DOME-6 and DOME-10 to DOME-19. Query Mapper Adapter, Schema Manager and DOME are stubs. No UI. | Only DOME-1 to DOME-6 are P1; DOME-10 to DOME-19 are P2 and P3. S4 and the step 3 README say the first cycle builds P1 only. For that reading, narrow `tests.scope` in build.yaml and add DOME-10 to DOME-19 to `out_of_scope` in sources.yaml. |
| H2 | Code writer `opus`; test writer, suite review, design review and report `sonnet`; 40 USD per call. | `fable` is the stronger, costlier choice for the code writer. |
| H3 | Role names FEDERATION_MANAGER, QUERY_MAPPER_ADAPTER, dome-publisher. | The specs name only `dome-publisher`. |
| H4 | Test values: retry delays 2, 4, 8 seconds, lease 15 seconds; ports 8690 to 8699. | V21 makes the delays and the lease deployment values. |
| H5 | Technology stack from the copy in the component. | STD-08 is still "proposed": the architect freezes the versions. |

## Open before a run

1. The gate (reviews and decisions above).
2. No DOME contract for the stub: the input holds no TMF620 v4 file and no seed offerings (`specs/reference/published/`, `specs/reference/seed/`). The approved steps do not hold them, so they were not added. Without them the test writer and the code writer each guess the DOME shape. O5 (token interface) and O6 (external reference attribute) are open with the DOME initiative.
3. No published contracts of the Query Mapper Adapter and the Schema Manager beyond the step 2 delta files.
4. There is no UI in this build. Check that the `ui` step of the run accepts a suite without browser scenarios, or leave it out with `--only`.
5. Commit and merge the component and this file first. The run reads the project folder.

## Commands for the run (not run)

From `simpl-spec-factory/`, only after the gate passes:

```sh
./factory all-checks dome-bridge
./factory check_gate dome-bridge
./factory run dome-bridge run1 --dry-run
./factory run dome-bridge run1
```

The run stops for the gate of step 45: every suite review blocker is fixed or rejected with a reason. The operator reads the report of step 70 before step 7 starts.

## Update 22 Dec 2026, afternoon

- Steps 2, 3 and 4 re-approved after A20 to A22; input refrozen at 3f49e717 plus the approval commit; stub has q and qFields (D6 amended).
- Gate of step 30 passes on the decisions Barry confirmed; D41, D42 and E7 (30a addendum) wait for his confirmation.
- Step 12b was not rerun: the 5 new criteria are not in inventory/links.json.
- The run (steps 40 to 70) is not started; commands as above.
