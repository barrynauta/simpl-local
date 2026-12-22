# DOME Marketplace Bridge: spec factory run, journal

Started 22 Dec 2026. Operator: Barry Nauta. Engine: ~/src/spec-factory at 65ac08a; project.yaml pins 849fd2a (the wrapper warns). Input: the approved steps 1 to 4 of the `dome-bridge` process, simpl-local 68e3aea9.

Scope of this session: handover steps 1 to 6 (`agents/handover-05-06.md`). No review agents, no build run.

## Step 10: collect

- 96 files copied into `specs/`; sha256 per file in `specs/SOURCES.json`. `collect_specs.py` does not apply (local files).
- `functional/bp-dome/README.md` is derived: the table rows of REQUIREMENTS.md section 5 written as `###` headings, so the step 12 parser reads them. Words unchanged.
- Story markup: already in the parser format. `gherkin.py --check`: 23 stories, 277 scenarios, 0 errors. `check_criteria.py`: 277 criteria (89 main, 188 corner), 0 errors, no AC-FMT warning. `check_files.py`: 0 errors.
- Not copied: validation folders, journal, DECISIONS.md, process README, SAT.md, RULES.
- project.yaml: story key `DOME` added, component `dome-bridge` added.
- `sources.yaml` leaves DOME-7 to DOME-9 and DOME-20 to DOME-23 out of the inventory (S3, V6). They stay in `specs/`.

## Steps 12a and 20a to 23a: scripted checks

| Step | Output |
|---|---|
| 12a inventory | 16 stories, 217 live criteria (56 of them P1), 0 incomplete; 3 APIs, 24 operations (19 Bridge, 3 Query Mapper Adapter, 2 Schema Manager); 12 process steps; 43 extraction issues (7 stories out of scope, 36 operation paths not matched) |
| 20a criteria | 10 pointers on 10 criteria (7 near duplicates, 3 limits without a value); 217 info lines |
| 21a API | 12 findings in 78 places, 7 rules |
| 22a process | 16 stories without a process link; 0 of 12 steps covered |
| 23a domain | 3 findings (no CDM mapped per API) |
| 29 feedback | 0 findings (no agent reviews yet) |
| 30b gate | NOT PASSED: 0 decisions. AI risk passed (minimal, level 1) |

Reading the counts:

- A-012 (COV-02, MUST, 36 places) is a parser gap, not a spec gap: the stories write `/domeBridge/v1/...`, the OpenAPI holds that base in `servers`, and the parser only strips `/v<n>` or `/tier<n>/v<n>`. For step 12b or an engine fix.
- COV-01 and the 22a findings follow from the missing `inventory/links.json` (step 12b). Run all-checks again after 12b.
- 23a: the data model is `specs/architecture/CDM.md`; it is not in the project's CDM snapshot, so the script cannot compare.

## Not done

10a, 10b, 12b, 20b to 23b, 29 (agent part), 30a: see HANDOVER.md. Steps 40 to 70: not started.

## DOME stub contract (22 Dec 2026)

- Operator decision (Barry, 22 Dec 2026): add a stub contract for DOME as a factory input. Not part of the approved steps 1 to 4.
- Added `specs/stubs/dome/`: TMF620 v4.1.0 productOffering subset (from github.com/tmforum-apis/TMF620_ProductCatalog at 24e69f30, repository licence Apache 2.0, the swagger file states none), 4 made-up seed offerings, README, LICENSE. sha256 in `specs/SOURCES.json`; `sources.yaml` and the `dome` stub line of `build.yaml` point at them.
- Open: O5 (token endpoint, stub-only here), O6 (external reference attribute, placeholder only), the matching rule of the search filters, the field for provider contact points, the lifecycleStatus of a new offering.

## 22 Dec 2026: operator decisions (Barry)

Barry, 22 Dec 2026: "1 all 2 add a stub contract 3 ok 4 move it up 5 go".

- Build scope: all Bridge stories, DOME-1 to DOME-6 and DOME-10 to DOME-19, as in build.yaml. For this run this replaces the "P1 first" answer of S4.
- DOME stub contract: added (specs/stubs/dome, TMF620 v4.1.0 subset, Apache 2.0).
- Role names FEDERATION_MANAGER and QUERY_MAPPER_ADAPTER accepted.
- Engine pin in project.yaml moved from 849fd2a to 65ac08a.
- Reviews 10a, 10b, 12b, 20b to 23b, 29 and 30 to run, then the gate.

## 22 Dec 2026: D6, D8, D15 carried into the stub contract, confirmed by Barry

- D6: matching rule written in the stub README and on the four quick-search parameters. D8: stub-only `providerContacts`. D15: stub-only `simplExternalReference` (property and query parameter, O6 still open), values in the non-retired seed records.
- Changed: `specs/stubs/dome/` (contract, seed, README); sha256 in `specs/SOURCES.json` recomputed.

## 22 Dec 2026: D6 amended in the stub contract, confirmed by Barry

- D6: the text goes in one stub-only parameter `q`; the attribute names are equality filters only. Changed: `specs/stubs/dome/` (contract, README); sha256 in `specs/SOURCES.json` recomputed.

## 22 Dec 2026: qFields added to the stub contract (D6), confirmed by Barry

- D6: stub-only query parameter `qFields` names the attributes `q` matches (default all four), so the Bridge can send the deployment's quick-search attributes (DOME-R09, DOME-6 AC2 and AC21). D6 text in `decisions.json` and `decisions.md` rewritten to the current rule.
- Changed: `specs/stubs/dome/` (contract, README). The seed records did not change. OpenAPI and the 4 seed records validated.

## 22 Dec 2026: input refrozen (step 10 again, after A20 to A22)

- Steps 2 and 3 changed (A20 to A22) and were approved again. 13 changed files of steps 1 to 4 copied again into `specs/`, same layout; nothing edited by hand. Steps 1 and 4 did not change. The stub files stay.
- sha256 of all files in `specs/SOURCES.json` recomputed. `local_source` commit: 3f49e717c208b9dbe48b9749e4570545912daff3. The approval (`validation/approvals.json`) is not committed yet: the approved files are those of the next commit on the branch. The spec files themselves are unchanged in the working tree against this commit.

## 22 Dec 2026: all-checks on the refrozen input

| Step | Output |
|---|---|
| 12a inventory | 16 stories, 222 live criteria, 0 incomplete; 3 APIs, 24 operations; 12 process steps; 43 extraction issues |
| 20a criteria | 10 pointers on 10 criteria; 222 info lines |
| 21a API | 10 script findings in 76 places (more places: the `traceparent` header, API-23, SHOULD) |
| 22a process | 0 findings; 12 of 12 steps covered |
| 23a domain | 3 script findings |
| 29 feedback | 74 findings (8 blocker, 40 major, 26 minor), same ids as before; 5 new criteria have no link yet (links.json of step 12b not rerun) |
| 30b gate | PASSED |

The agent reviews (10a to 23b) were not run again.

## 22 Dec 2026: step 30a addendum (proposals)

- The scripts gave no new blocker or major. The changed criteria and OpenAPI gave three points: D41 (404 on a retire records WITHDRAWN, A20; `refined_by` set on D17), D42 (order of the 406 check), E7 (restart of the Bridge for "schema not in memory"). All three are proposals, not yet confirmed. No earlier decision text changed; `decisions.md` and `glossary.md` updated.
- 30b gate after them: PASSED; 54 decisions; blockers open 0; majors without default 0; findings with several decisions 2 (F-011 and B-002, D17 and D41, expected).

## 22 Dec 2026, 18:5x: stack file format for check_stack.py

Step verify stopped: check_stack.py read the parent of specs/architecture/technology-stack-dome-bridge.yaml as a string. The file used the short form (parent g:a:v, java: 25, group:artifact items, frontend: none); the script reads the structured form of the other stack files. Converted the format in this copy only (content unchanged; sha256 in SOURCES.json updated). The approved original in dome-bridge/02-architecture keeps the short form until the next step 2 round. Dry check: 36 of 38 match. Engine follow-up: make check_stack.py accept the short form (not now: Quadrant run 2b uses the engine checkout).

## 22 Dec 2026, 18:56 to 23:17: run 1, three suite harness bugs, GOOD ENOUGH

- Run 1 first ended NOT GOOD ENOUGH: 8 of 222 criteria; 248 of 427 scenarios errored before reaching the Bridge. Cause: the suite harness, not the build.
- Test bugs fixed by the orchestrator (Barry's go for a test-side patch round), each with `--reseal "why"`:
  1. `environment.py`: no `before_step` hook set `context.step`; the steps folder was not on `sys.path`, so `own`, `operations` and `then` did not import inside steps.
  2. `environment.py`, `given.py`: the scenario counter and the circuit counter were changed in scenario hooks; behave drops those after each scenario, so every scenario used the same service id and the circuit was never healed. Both now live on `context.world`.
  3. `then.py`: "no onboarding is stored" compared two 404 bodies with different correlationIds.
- One fix round of the code writer ran on 70 failures (before fixes 2 and 3; most were caused by bug 2).
- Engine moved twice during the run (65ac08a to f91137b, then 49c1ab3 with PR #66); verify was rerun on 49c1ab3.
- Final: 358 of 358 API scenarios passed in the first final run; GOOD ENOUGH, 209 of 222 criteria (94.1 %), 0 server errors, 0 runtime errors, coverage 95.8 %, stack 37 of 38. The 11 unstable scenarios need a store with no onboarding and the second final run had one (E5, environment).
- Export: gitleaks flagged the local test realm password in build/work/tools/restore-test.sh; a `gitleaks:allow` comment was added on that line.
- Engine follow-ups: skip the UI step for builds with no UI; reset the stack before the rerun in the fix step; let check_stack.py read the short stack form.
