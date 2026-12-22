# Inventory review: dome-bridge

Step 12b. Checks the output of `extract_inventory.py` and adds links and vocabulary. It does not judge the specs.

## Extraction issues

The inventory lists 43 issues.

| Issue | Parser error or real | What to change |
|---|---|---|
| DOME-7, 8, 9, 20, 21, 22, 23: out of scope in sources.yaml (7) | Real. A declared scope choice (decisions S3 and V6), reported as intended. | Nothing. These could be listed apart from parser issues. |
| "names <method> /domeBridge/v1/..., which is in no API entry file" for DOME-1 to 6 and DOME-10 to 19 (36) | Parser error. The OpenAPI server URL ends in `/domeBridge/v1` and the paths are listed below it. | Remove the path part of `servers[].url` from a named path before matching. Also match a concrete id (`/offerings/svc-1`) to the template `/offerings/{aiServiceId}`. |

Two further points that the script does not report:

- "stories naming an operation: 0" follows from the error above. The `Traces to:` lines also name operationIds. The script could read these as operation references.
- `Traces to:` lines name process steps as `BP-DOME.01`. The script's pattern expects `BP7.2.1`, so `bp_steps` is empty. The pattern could also accept the ids found in `bp_requirements`.

## Spot check

Ten stories picked at random. Each clause (keyword and words) was compared with the source file by a second, independent parse.

| Story | Criteria | Clauses | Result |
|---|---|---|---|
| DOME-1 | 4 | 15 | OK |
| DOME-4 | 4 | 19 | OK |
| DOME-6 | 26 | 113 | OK |
| DOME-11 | 13 | 54 | OK |
| DOME-13 | 19 | 92 | OK |
| DOME-14 | 19 | 135 | OK |
| DOME-15 | 33 | 182 | OK |
| DOME-17 | 15 | 71 | OK |
| DOME-18 | 8 | 37 | OK |
| DOME-19 | 7 | 30 | OK |

## How the links were made

- Operation, named: the criterion names the method and path, or the operationId in its `Traces to:` line.
- Schema Manager operation, inferred: the criterion names the Schema Manager holding or failing to provide a DOME schema.
- Process step, named: the story's `Traces to:` line names the step, and the criterion matches it by requirement id, failure exit or success path.
- Process step, inferred: the same match, where the story does not name the step.
- Pure input, version and role checks have no step link, unless the step lists the requirement or the failure exit.

## Coverage from the links

**Criteria with no operation and no requirement:** none (0 of 217).

**Criteria with no operation:** none.

**Criteria with an operation and no process step (77):**

- DOME-1/AC2-4
- DOME-2/AC6, AC9-10
- DOME-3/AC3-5
- DOME-5/AC5
- DOME-6/AC9, AC15-18, AC22-26
- DOME-10/AC5, AC10, AC14
- DOME-11/AC4-5, AC10-13
- DOME-12/AC4, AC6, AC8, AC10-11, AC13, AC15-17
- DOME-13/AC3-4, AC8-13, AC15-17
- DOME-14/AC4-5, AC11, AC17-18
- DOME-15/AC3, AC6-7, AC14-15, AC30-32
- DOME-16/AC2, AC8, AC13-15
- DOME-17/AC2, AC9, AC14
- DOME-18/AC5-6, AC8
- DOME-19/AC3-5, AC7

**Operations with no criterion (3 of 24):**

- `query-mapper-adapter:GET /searchScopes`
- `query-mapper-adapter:GET /selfDescriptions`
- `query-mapper-adapter:POST /selfDescriptions/advancedSearch`

The stories for the neighbour components are out of scope in `sources.yaml`.

**Process requirements with no criterion:** none (0 of 12).

## Vocabulary

### Actors and roles

| Actor or role | Criteria |
|---|---|
| Federation Manager (role) | DOME-1/AC1-2, AC4; DOME-2/AC1-6, AC8; DOME-3/AC1-2, AC4-5; DOME-4/AC1-4; DOME-5/AC1, AC3-6; DOME-6/AC8, AC15; DOME-10/AC1-15; DOME-11/AC1-13; DOME-12/AC1-4, AC6-17; DOME-13/AC1-19; DOME-14/AC1-7, AC9-19; DOME-15/AC6; DOME-16/AC13; DOME-17/AC14; DOME-18/AC1-8; DOME-19/AC1-7 |
| Query Mapper Adapter (service account) | DOME-5/AC2; DOME-6/AC1-7, AC9-10, AC12-14, AC16-25 |
| Governance Authority AI services (GA AI services, service account) | DOME-14/AC6, AC8; DOME-15/AC1-2, AC9-33 |
| DOME (external marketplace) | DOME-6/AC1, AC3-5, AC10, AC12, AC18-20; DOME-12/AC1-2, AC7-8, AC14; DOME-14/AC2-3, AC9, AC12-16, AC19; DOME-15/AC1, AC4-5, AC8-9, AC15-16, AC20-22, AC24-27, AC33; DOME-16/AC1, AC4, AC9-11; DOME-17/AC1, AC5-7, AC10-12, AC15 |
| Schema Manager | DOME-2/AC1, AC4; DOME-12/AC1, AC3; DOME-15/AC14; DOME-16/AC6 |
| Replica (of the Bridge) | DOME-15/AC15; DOME-16/AC8; DOME-17/AC9 |
| Consumer | no criterion; BP-DOME.03 |

### Statuses

| Of | Status | Criteria |
|---|---|---|
| Onboarding | REQUESTED | DOME-10/AC1, AC3, AC6, AC8, AC11; DOME-11/AC1-2, AC4-6, AC9, AC11-13; DOME-12/AC4; DOME-13/AC19; DOME-18/AC1, AC4-7 |
| Onboarding | CLARIFICATION_REQUESTED | DOME-10/AC7; DOME-11/AC6-8; DOME-18/AC2; DOME-19/AC1, AC3-4, AC6-7 |
| Onboarding | APPROVED | DOME-10/AC12; DOME-11/AC1, AC3-4, AC7, AC10-12; DOME-12/AC1-3, AC6, AC8-12, AC15-17; DOME-13/AC5; DOME-15/AC2; DOME-18/AC3; DOME-19/AC2 |
| Onboarding | REJECTED | DOME-10/AC3; DOME-11/AC2, AC9 |
| Onboarding | CONNECTED | DOME-10/AC2; DOME-11/AC3; DOME-12/AC1, AC7, AC12, AC14; DOME-13/AC1, AC3-4, AC6-11, AC14-17; DOME-14/AC1-3, AC5-6, AC9-10, AC12-19; DOME-15/AC1, AC3-4, AC8-28, AC30-33 |
| Onboarding | DEACTIVATING | DOME-10/AC13; DOME-14/AC1-2, AC7-8, AC12-16, AC19; DOME-16/AC7 |
| Onboarding | DEACTIVATED | DOME-10/AC11; DOME-13/AC2, AC18-19; DOME-14/AC1-2, AC4, AC6, AC10, AC12-16 |
| Onboarding and offering | WITHDRAWN | DOME-10/AC8; DOME-14/AC2-3, AC9, AC12-16; DOME-15/AC11, AC19, AC29; DOME-16/AC3; DOME-17/AC1, AC3, AC5, AC11, AC15; DOME-18/AC1-2 |
| Offering | PUBLISHING | DOME-14/AC12, AC15; DOME-15/AC1, AC10-11, AC15, AC17-19, AC21, AC23; DOME-17/AC4 |
| Offering | PUBLISHED | DOME-15/AC1, AC5, AC13, AC24; DOME-16/AC1, AC4, AC6-7, AC9-15; DOME-17/AC1, AC7, AC10, AC12-14 |
| Offering | ALIGNING | DOME-14/AC13; DOME-16/AC1, AC5, AC8; DOME-17/AC8 |
| Offering | WITHDRAWING | DOME-14/AC14; DOME-17/AC1, AC5-6, AC9, AC11, AC15 |
| Offering | FAILED | DOME-14/AC3, AC9, AC16, AC19; DOME-15/AC4, AC8, AC10, AC12, AC17-18, AC25-28, AC33; DOME-16/AC9-12; DOME-17/AC5-7, AC10-13, AC15 |
| Profile change | PENDING | DOME-13/AC1 (the word "pending" also in other DOME-13 criteria) |
| Profile change (also the decision value) | CONFIRMED | DOME-13/AC7-10, AC12, AC16, AC18 |
| Profile change (also the decision value) | REFUSED | DOME-13/AC6 |
| DOME offering (lifecycleStatus) | retired | DOME-14/AC9, AC12; DOME-15/AC11, AC19-20; DOME-17/AC1, AC6, AC11 |
| DOME part of a search (adapter contract) | OK, DEGRADED, ERROR | no criterion |

### Main data objects

| Object | Criteria |
|---|---|
| Discovery configuration | DOME-2/AC1, AC3-5, AC7-8; DOME-3/AC1-2; DOME-4/AC1-3; DOME-5/AC1-7; DOME-6/AC7, AC14 |
| DOME environment | DOME-1/AC1, AC4; DOME-2/AC1, AC3, AC8; DOME-4/AC1; DOME-10/AC10; DOME-12/AC2, AC10-12, AC14 |
| DOME search schema | DOME-2/AC1, AC4; DOME-6/AC10, AC12 |
| DOME publication schema | DOME-12/AC1, AC3; DOME-15/AC1, AC3, AC9, AC14; DOME-16/AC6, AC14 |
| Onboarding | DOME-2/AC2; DOME-10 to DOME-14 (most criteria); DOME-15/AC1-4, AC8-28, AC30-33; DOME-16/AC7; DOME-18/AC1-8; DOME-19/AC1-7 |
| Onboarding profile, profile change | DOME-13/AC1-19; DOME-18/AC1 |
| Correction | DOME-19/AC1-7 |
| Publication connection | DOME-12/AC1-17 |
| DOME credential, secret | DOME-2/AC2; DOME-12/AC1-17; DOME-14/AC3, AC6, AC10, AC19; DOME-15/AC27-28; DOME-16/AC11-12; DOME-17/AC12-13 |
| Offering (DOME offering) | DOME-6/AC1, AC3, AC10, AC12, AC19-20; DOME-14 to DOME-17 (most criteria) |
| Offering record | DOME-15/AC5, AC13-14, AC21-22; DOME-16/AC9-10; DOME-17/AC7, AC10, AC15 |
| AI service (and its description) | DOME-14/AC2-3, AC6, AC8; DOME-15/AC1-2, AC5-7, AC9-33; DOME-16/AC1-7, AC9-15 |
| Audit entry (structured log) | DOME-2/AC8-10; DOME-12/AC8; DOME-15/AC9 |
| Technical log | DOME-6/AC5; DOME-12/AC5; DOME-14/AC10 |

### Words that may mean the same

| Words | Where |
|---|---|
| "offering" and "offering record" or "record" | DOME-15 to DOME-17; `GET /offerings/{aiServiceId}` |
| "onboarding" and "onboarding request" | DOME-10, DOME-18; BP-DOME.06 |
| "credential", "DOME credentials", "secret", "DOME credential secret" | DOME-12, DOME-14, DOME-15/AC27-28; BP-DOME.08, BP-DOME.10 |
| "correction" and "answer to a clarification" | DOME-19; BP-DOME.07 |
| "rejects" and "refuses" (DOME says no) | DOME-14/AC3, AC15; DOME-15/AC27; DOME-17/AC7; decision values REJECTED and REFUSED |
| "withdrawn" and "retired" | state WITHDRAWN, DOME lifecycleStatus retired: DOME-14/AC9; DOME-17/AC1 |
| "change", "patch", "align" (of an offering) | DOME-16/AC1; DOME-15/AC12; BP-DOME.12 |
| "active" and "connected" (onboarding) | BP-DOME.06 failure exit; state CONNECTED |
| "DOME discovery enabled" and "DOME search scope offered" or "selected" | DOME-2, DOME-6/AC13-14; BP-DOME.01, BP-DOME.03 |
| "DOME", "DOME Marketplace" | throughout |
| "publication request" and `publishOffering` | DOME-14/AC6; DOME-15 |
| "degraded" and the Bridge answers `domeError` or `domeUnavailable` | BP-DOME.04, BP-DOME.05; DOME-6/AC4-5 |

One word with two objects: "withdraw" and WITHDRAWN apply to an onboarding request (DOME-18) and to an offering (DOME-17).

## Totals

| Links | Named | Inferred | Total |
|---|---|---|---|
| To Bridge operations | 274 | 0 | 274 |
| To Schema Manager operations | 0 | 6 | 6 |
| To process requirements | 130 | 14 | 144 |
| All | 404 | 20 | 424 |
