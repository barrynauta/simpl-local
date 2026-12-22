# AC review (step 20b): dome-bridge

Judgement checks on the 217 live criteria of DOME-1 to DOME-6 and DOME-10 to DOME-19. Findings in `ac-findings.json`.

## Summary

27 findings: 6 blocker, 16 major, 5 minor.

| Check | blocker | major | minor | total |
|---|---|---|---|---|
| AC-C01 | 0 | 6 | 2 | 8 |
| AC-C02 | 3 | 2 | 0 | 5 |
| AC-C03 | 1 | 1 | 1 | 3 |
| AC-C04 | 0 | 1 | 0 | 1 |
| AC-C05 | 2 | 0 | 0 | 2 |
| AC-C07 | 0 | 6 | 2 | 8 |

AC-C06 (scope): no finding.

Five findings with the most impact on a build:

1. F-001: the DOME query, matching rule, paging and call count are not defined.
2. F-004: the publication schema fields, required rule and TMF620 mapping are not defined.
3. F-006: the credential secret format and the write authentication without a token endpoint are not defined.
4. F-005: the external reference attribute is not named, so the duplicate protection cannot be built against the stub or tested.
5. F-002: the provider contact point has no source property in DOME.

## Blockers

Step 30 has to close each of these.

- F-001 (DOME-6): Which DOME requests does one search send, with which query parameters and matching rule, and how are total, page and size derived from the answers?
- F-002 (DOME-6/AC1): In which DOME property, and with which field names, does a contact point arrive and leave the Bridge?
- F-003 (DOME-6): Does the Bridge leave retired offerings out of search results and totals?
- F-004 (DOME-15/AC3): What are the fields of the publication schema, how is required expressed, and which TMF620 property does each field fill?
- F-005 (DOME-15): Which attribute and query parameter does this build use, and in what value format (data space id and aiServiceId)?
- F-006 (DOME-12): Which path and keys does the secret have, and what does the Bridge send to DOME on create and patch when no token endpoint is declared?

## Per story

Only criteria with a finding are listed; all others passed AC-C02, AC-C03 and AC-C05. A story-level finding appears on the criteria it touches. Component-wide findings (AC-C07) that name no criterion: F-023.

### DOME-1

No finding.

### DOME-2

| AC | Findings | Severity |
|---|---|---|
| AC4 | F-018 | major |
| AC7 | F-022 | major |
| AC8 | F-016, F-022 | major |
| AC9 | F-016 | major |
| AC10 | F-016 | major |

### DOME-3

No finding.

### DOME-4

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-014 | major |
| AC3 | F-014 | major |

### DOME-5

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-015 | major |

### DOME-6

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-001, F-002, F-019 | blocker |
| AC2 | F-001 | blocker |
| AC3 | F-003 | blocker |
| AC4 | F-001, F-013 | blocker |
| AC5 | F-013, F-019, F-024 | major |
| AC6 | F-013 | major |
| AC10 | F-001 | blocker |
| AC12 | F-001, F-003 | blocker |
| AC16 | F-013 | major |
| AC17 | F-013 | major |
| AC19 | F-001, F-003 | blocker |
| AC20 | F-001, F-003 | blocker |
| AC21 | F-001 | blocker |

### DOME-10

| AC | Findings | Severity |
|---|---|---|
| AC3 | F-015 | major |
| AC8 | F-015 | major |
| AC11 | F-015 | major |

### DOME-11

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-027 | minor |
| AC3 | F-017 | major |

### DOME-12

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-006, F-021 | blocker |
| AC2 | F-006 | blocker |
| AC7 | F-006 | blocker |
| AC8 | F-016 | major |
| AC9 | F-018, F-021 | major |
| AC10 | F-018 | major |
| AC12 | F-006 | blocker |
| AC14 | F-006 | blocker |

### DOME-13

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-025 | minor |
| AC19 | F-015 | major |

### DOME-14

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-007, F-012 | major |
| AC2 | F-012 | major |
| AC3 | F-012 | major |
| AC4 | F-007, F-017 | major |
| AC6 | F-012, F-021 | major |
| AC8 | F-017 | major |
| AC9 | F-012 | major |
| AC10 | F-012, F-018 | major |
| AC12 | F-012 | major |
| AC13 | F-012 | major |
| AC14 | F-012 | major |
| AC15 | F-012 | major |
| AC16 | F-012 | major |
| AC19 | F-005 | blocker |

### DOME-15

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-004 | blocker |
| AC2 | F-017 | major |
| AC3 | F-004, F-017 | blocker |
| AC8 | F-019 | major |
| AC9 | F-004, F-016 | blocker |
| AC15 | F-012 | major |
| AC16 | F-005, F-010 | blocker |
| AC20 | F-005, F-010 | blocker |
| AC25 | F-019 | major |
| AC26 | F-005, F-010 | blocker |
| AC27 | F-006 | blocker |
| AC28 | F-006 | blocker |
| AC31 | F-020 | major |
| AC32 | F-009 | major |
| AC33 | F-005 | blocker |

### DOME-16

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-004, F-026 | blocker |
| AC8 | F-012 | major |
| AC9 | F-011 | major |
| AC14 | F-004 | blocker |

### DOME-17

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-008 | major |
| AC5 | F-005 | blocker |
| AC7 | F-011 | major |
| AC9 | F-012 | major |
| AC11 | F-005 | blocker |
| AC15 | F-005 | blocker |

### DOME-18

| AC | Findings | Severity |
|---|---|---|
| AC7 | F-015 | major |

### DOME-19

| AC | Findings | Severity |
|---|---|---|
| AC6 | F-020 | major |

## Cross-story

Consistency (AC-C04): F-015.

- Versions and leftover fields after a new request or a new configuration are not defined across DOME-2, DOME-5, DOME-10, DOME-13 and DOME-18.
- Actor names, state names and problem types match between the stories, the OpenAPI and the state models.
- Word pairs of `inventory-review.md` (offering and record, rejects and refuses, withdrawn and retired) do not change behaviour. REJECTED (onboarding) and REFUSED (profile change) are distinct values in the contract.
- The order of the publish checks while DEACTIVATING (DOME-14/AC8 against the state table) is in F-018 (AC-C07).

## 20a triage

| Code | Hits | Real | Harmless | Example of a harmless hit |
|---|---|---|---|---|
| AC-S12 | 7 | 0 | 7 | DOME-6/AC22 against AC9: size 0 and size 101 are the two ends of one range. |
| AC-W05 | 3 | 0 | 3 | DOME-15/AC16 'When the Bridge retries': the delays are given in the story (10, 30, 90 seconds). |
| AC-S10 (info) | 217 | 0 | 217 | The text outside the clauses is the 'Traces to' line. |

The other S12 hits (DOME-10/AC11, AC7, AC12; DOME-13/AC5; DOME-14/AC7; DOME-17/AC8) differ in the start state. DOME-16/AC4 'fails the first attempt' can only mean a technical error, because only those are retried. F-010 also touches DOME-15/AC16 and AC20, for another reason than W05.

## Coverage

Findings per story (story-level and criterion-level, component-wide ones without a criterion left out): DOME-15 10, DOME-6 6, DOME-14 6, DOME-12 4, DOME-16 4, DOME-17 4, DOME-2 3, DOME-11 2, DOME-13 2, DOME-4 1, DOME-5 1, DOME-10 1, DOME-18 1, DOME-19 1, DOME-1 0, DOME-3 0.

- From the links, three operations have no criterion: getSearchScopes, quickSearch and advancedSearch of the Query Mapper Adapter. Their stories are out of scope for this build.
- All 12 process requirements have a criterion.
