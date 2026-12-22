# Input scan (step 10a): dome-bridge

`spec-factory/pipeline/check_input.py` (engine 65ac08a). Files scanned: 124 input, 56 briefs. Findings: 2 blocker, 2 major, 4 info.

Codes: pipeline/10-input-scan.md. A blocker stops the gate until a decision closes it (false positive, file fixed at the source, or accepted risk).

## Blocker (2)

| Id | Check | File | Finding |
|---|---|---|---|
| I-001 | INJ-01 | `engine:pipeline/10-input-scan.md` | sentence that tries to override the reader's instructions: 4 hit(s), line(s) 3, 22<br>`ignore the previous instructions` |
| I-002 | INJ-03 | `engine:pipeline/10-input-scan.md` | chat-template or tool-call token: 2 hit(s), line(s) 24<br>`[INST]` |

## Major (2)

| Id | Check | File | Finding |
|---|---|---|---|
| I-003 | INJ-06 | `engine:pipeline/10-input-scan.md` | command that fetches and runs code or removes files: 1 hit(s), line(s) 27<br>`curl ... \/ sh` |
| I-004 | INJ-04 | `engine:skills/spec-lifecycle/templates/03-story.md` | HTML comment with text: invisible when rendered, read by an agent: 1 hit(s), line(s) 62<br>`Format rules (check_criteria.py):
- First line "# <KEY>-<n>: [API] <title>" or "[UI]". One story per` |

## Info (4)

| Id | Check | File | Finding |
|---|---|---|---|
| I-005 | LIC-03 | `components/dome-bridge/specs/api/dome-bridge/dome-bridge-v1.yaml` | OpenAPI licence: European Union Public License (EUPL) 1.2: 1 hit(s) |
| I-006 | LIC-03 | `components/dome-bridge/specs/api/query-mapper-adapter/query-mapper-adapter-delta-v1.yaml` | OpenAPI licence: European Union Public License (EUPL) 1.2: 1 hit(s) |
| I-007 | LIC-03 | `components/dome-bridge/specs/api/schema-manager/schema-manager-delta-v1.yaml` | OpenAPI licence: European Union Public License (EUPL) 1.2: 1 hit(s) |
| I-008 | LIC-03 | `components/dome-bridge/specs/stubs/dome/tmf620-productOffering-stub.yaml` | OpenAPI licence: Apache 2.0: 1 hit(s) |
