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
