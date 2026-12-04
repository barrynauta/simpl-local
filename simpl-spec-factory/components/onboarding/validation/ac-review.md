# AC review (step 20b): onboarding

Judgement checks on the 567 live acceptance criteria of 132 stories, against the frozen input set in `../specs/` (stories, OpenAPI `onboarding-v1.yaml`, `onboarding-tier1-v2.yaml`, `applicationinfo-v1.yaml`, BP03A), the step 12 inventory and the step 20a pointers. Findings: [`ac-findings.json`](./ac-findings.json).

Choices made where the brief left room:

- **One finding per question.** When the same gap shows up in several stories, it is one `cross` finding that lists every criterion involved. Findings are not repeated per criterion.
- **Contradictions between a criterion and the OpenAPI are blockers** when the two lead to different observable behaviour (a status code, a method, a body field). The brief defines a contradiction as a blocker, and test writer and code writer would follow different sources.
- **Legacy path names that map one to one** to an OpenAPI operation (as step 12b already mapped them) are not findings of their own. They are part of F-011 only where the method differs or two actions collide.
- **The state machine and other Confluence pages** linked from the stories are outside the input set and were not read. Where a criterion depends on them, that is a finding (F-005).
- **20a triage is per pointer** (541). The 128 info lines (AC-S09, AC-S10) are not pointers and are not triaged. A pointer counts as `real` when a finding lists its code in `from_20a` and targets its criterion or story.
- **OWASP and MSV rule ids** are cited in the AC-C07 findings they support, as the brief asks.

## Summary

83 findings: **14 blockers**, 56 major, 13 minor.

| Check | Blocker | Major | Minor | Total |
|---|---|---|---|---|
| AC-C01 Completeness | 0 | 11 | 1 | 12 |
| AC-C02 Testability | 1 | 2 | 2 | 5 |
| AC-C03 Ambiguity | 2 | 11 | 3 | 16 |
| AC-C04 Consistency | 6 | 12 | 4 | 22 |
| AC-C05 Correctness against API and process | 5 | 6 | 1 | 12 |
| AC-C06 Scope | 0 | 2 | 2 | 4 |
| AC-C07 Cross-cutting | 0 | 12 | 0 | 12 |
| **Total** | **14** | **56** | **13** | **83** |

### The 5 findings with the most impact on a build

1. **F-001** Status codes in the criteria that the OpenAPI does not declare. Approve, reject, request-revision and submit declare only 200, 401, 403, 500, while 18 criteria expect 400, 404, 409 or 422. This decides every error path of the request lifecycle.
2. **F-005** The state machine is only a Confluence link. Every transition, and the answer to a forbidden one, depends on a table the builder cannot read.
3. **F-006** ERROR, FAULT, REJECTED and REJECTION name the rule outcomes inconsistently, and the OpenAPI has no ERROR. The retry endpoint `evaluateFaultRules`, the retry button and the status evaluation of SIMPL-10611 all depend on this.
4. **F-011** Paths and methods differ from the OpenAPI. Two criteria (SIMPL-5190/AC1, SIMPL-5193/AC1) use the same `POST .../document` for two different actions by two roles.
5. **F-014** The criteria of SIMPL-10611 each cover one pure outcome, with no precedence when outcomes mix. This decides automatic approval.

## Blockers

Step 30 has to close these.

| Id | Target | Question |
|---|---|---|
| F-001 | cross (5504, 5505, 6270, 6275, 7924, 10820, 10821, 24176, 20519) | For the state-changing operations, does the OpenAPI gain the 400, 404, 409 and 422 responses the criteria ask for, or do the criteria change to the declared responses? |
| F-002 | cross (6275, 7924, 10820, 10821) | Does a successful submit return 200 with a body, or 204 without? |
| F-003 | cross (5504/AC3, AC5; 5505/AC4, AC6) | Approve or reject on an already decided request: refused with an error, or an idempotent 200? |
| F-004 | cross (5504/AC1, 5505/AC1, 8228/AC6, 278/AC1) | From which statuses may a NOTARY approve and reject ('new' does not exist)? |
| F-005 | cross (6273, 10611, 6248, 7924, 10820) | Can the state machine (states, transitions, triggering role or job, answer to a forbidden transition) be added to the input set? |
| F-006 | cross (6362, 8226, 10611, 10820, 12206, 20623) | Is FAULT the retryable technical error (so every 'ERROR' means FAULT), and REJECTED the only negative outcome? |
| F-007 | cross (6248, 9745, 9746, 22405) | Is the timeframe a number plus HOUR, DAY or YEAR, what does the expiry job compute from it, and is 0 allowed? |
| F-008 | cross (6248, 19833/AC6, 10115) | On expiry, is the request REJECTED (deleted later) or deleted at once, and which e-mail is sent? |
| F-009 | cross (2815, 3910, 15909, 18603, 22684/AC2) | Which single registration specification is current, and is the form part of this component or Keycloak? |
| F-010 | cross (5152, 4655, 4690, 4649, 6275/AC4, 6283/AC6, 6284/AC2, 13256/AC1) | Per role, in which statuses may comments be added and documents be requested or uploaded, and what is returned otherwise? |
| F-011 | cross (5152, 5190, 5193, 8410, 9745, 5115, 6270, 31472, 24286) | Is the OpenAPI binding for every path and method, with legacy paths read as the OpenAPI operation of the same action? |
| F-012 | SIMPL-5193 | Does the applicant send a mime type on upload, or does it come from the requested document? |
| F-013 | SIMPL-5190 | Is the requested mime type a reference by id, and what is the 404 for? |
| F-014 | SIMPL-10611 | What is the precedence between ERROR, required REJECTED, non-required REJECTED and auto-approval? |

## Per story

Stories with at least one finding. A finding on a story key (not on one criterion) is listed as `(story)`. Severity is the highest of the findings on that row. Stories with no finding: SIMPL-275, 4653, 8227, 8887, 13257, 18329, 18911, 20250, 20516, 20637, 23302, 24262, 24267, 24271, 31308, 31473.

### SIMPL-246

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-071 | minor |
| AC2 | F-071 | minor |
| AC3 | F-031 | major |

### SIMPL-255

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-071 | minor |
| AC2 | F-071 | minor |
| AC3 | F-031 | major |

### SIMPL-256

| AC | Findings | Severity |
|---|---|---|
| (story) | F-030 | major |
| AC1 | F-072 | minor |

### SIMPL-257

| AC | Findings | Severity |
|---|---|---|
| (story) | F-075 | minor |

### SIMPL-259

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-071 | minor |
| AC2 | F-073 | minor |

### SIMPL-260

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-071 | minor |
| AC2 | F-071 | minor |

### SIMPL-261

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-072 | minor |
| AC2 | F-032 | major |
| AC4 | F-072 | minor |

### SIMPL-263

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-033 | major |

### SIMPL-264

| AC | Findings | Severity |
|---|---|---|
| AC3 | F-034 | major |

### SIMPL-266

| AC | Findings | Severity |
|---|---|---|
| AC3 | F-034 | major |

### SIMPL-271

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-071 | minor |
| AC2 | F-071 | minor |
| AC3 | F-031 | major |

### SIMPL-272

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-071 | minor |
| AC2 | F-071 | minor |
| AC3 | F-031 | major |

### SIMPL-273

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-033 | major |

### SIMPL-274

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-033 | major |
| AC3 | F-023, F-074 | major |

### SIMPL-276

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-033 | major |

### SIMPL-277

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-072 | minor |

### SIMPL-278

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-004 | blocker |
| AC4 | F-072 | minor |

### SIMPL-1148

| AC | Findings | Severity |
|---|---|---|
| (story) | F-030, F-069 | major |
| AC2 | F-023 | major |

### SIMPL-1152

| AC | Findings | Severity |
|---|---|---|
| (story) | F-030 | major |

### SIMPL-2815

| AC | Findings | Severity |
|---|---|---|
| (story) | F-030 | major |
| AC1 | F-009 | blocker |
| AC2 | F-009 | blocker |
| AC3 | F-009 | blocker |
| AC4 | F-009 | blocker |
| AC5 | F-009 | blocker |

### SIMPL-3910

| AC | Findings | Severity |
|---|---|---|
| (story) | F-030 | major |
| AC1 | F-009 | blocker |
| AC2 | F-009 | blocker |
| AC3 | F-009 | blocker |
| AC4 | F-009 | blocker |
| AC5 | F-009 | blocker |
| AC6 | F-009 | blocker |

### SIMPL-4637

| AC | Findings | Severity |
|---|---|---|
| (story) | F-035 | major |
| AC1 | F-024, F-033, F-034 | major |
| AC4 | F-015 | major |

### SIMPL-4649

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-010 | blocker |
| AC2 | F-078 | minor |
| AC4 | F-036 | major |

### SIMPL-4650

| AC | Findings | Severity |
|---|---|---|
| AC3 | F-016 | major |
| AC5 | F-082 | minor |
| AC6 | F-016 | major |

### SIMPL-4652

| AC | Findings | Severity |
|---|---|---|
| AC4 | F-072 | minor |

### SIMPL-4655

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-010, F-015 | blocker |

### SIMPL-4690

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-010, F-015 | blocker |

### SIMPL-4697

| AC | Findings | Severity |
|---|---|---|
| AC5 | F-034 | major |

### SIMPL-4699

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-033 | major |
| AC3 | F-034 | major |

### SIMPL-4746

| AC | Findings | Severity |
|---|---|---|
| AC3 | F-072 | minor |
| AC4 | F-037 | major |

### SIMPL-4747

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-037 | major |
| AC4 | F-078 | minor |

### SIMPL-5114

| AC | Findings | Severity |
|---|---|---|
| (story) | F-038 | major |
| AC3 | F-039 | major |
| AC4 | F-037 | major |
| AC6 | F-022, F-041 | major |

### SIMPL-5115

| AC | Findings | Severity |
|---|---|---|
| (story) | F-042 | major |
| AC1 | F-011 | blocker |
| AC6 | F-022 | major |

### SIMPL-5123

| AC | Findings | Severity |
|---|---|---|
| (story) | F-043 | major |

### SIMPL-5152

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-010, F-011 | blocker |
| AC7 | F-028 | major |

### SIMPL-5190

| AC | Findings | Severity |
|---|---|---|
| (story) | F-013 | blocker |
| AC1 | F-011 | blocker |
| AC2 | F-021 | major |

### SIMPL-5193

| AC | Findings | Severity |
|---|---|---|
| (story) | F-012 | blocker |
| AC1 | F-011 | blocker |
| AC2 | F-021 | major |
| AC3 | F-016 | major |
| AC7 | F-016 | major |
| AC10 | F-028 | major |

### SIMPL-5236

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-025 | major |
| AC2 | F-025, F-044 | major |
| AC3 | F-044 | major |
| AC7 | F-022 | major |
| AC8 | F-028 | major |

### SIMPL-5504

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-004, F-019, F-070 | blocker |
| AC3 | F-001, F-003 | blocker |
| AC4 | F-001 | blocker |
| AC5 | F-003 | blocker |

### SIMPL-5505

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-004 | blocker |
| AC2 | F-001 | blocker |
| AC4 | F-001, F-003 | blocker |
| AC5 | F-001 | blocker |
| AC6 | F-003 | blocker |

### SIMPL-5691

| AC | Findings | Severity |
|---|---|---|
| (story) | F-040 | major |
| AC3 | F-039 | major |
| AC7 | F-039 | major |

### SIMPL-5693

| AC | Findings | Severity |
|---|---|---|
| (story) | F-040 | major |
| AC1 | F-025, F-044 | major |

### SIMPL-5698

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-032 | major |
| AC4 | F-032 | major |

### SIMPL-6248

| AC | Findings | Severity |
|---|---|---|
| (story) | F-045 | major |
| AC1 | F-005, F-007, F-023 | blocker |
| AC2 | F-008 | blocker |
| AC3 | F-008 | blocker |

### SIMPL-6270

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-011, F-080 | blocker |
| AC2 | F-001 | blocker |
| AC3 | F-022, F-046 | major |
| AC4 | F-001 | blocker |
| AC5 | F-001 | blocker |

### SIMPL-6273

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-005 | blocker |
| AC2 | F-005 | blocker |

### SIMPL-6275

| AC | Findings | Severity |
|---|---|---|
| (story) | F-030 | major |
| AC1 | F-002 | blocker |
| AC2 | F-001, F-020, F-027 | blocker |
| AC3 | F-001, F-020, F-027 | blocker |
| AC4 | F-001, F-010, F-027 | blocker |
| AC6 | F-001 | blocker |
| AC7 | F-001 | blocker |

### SIMPL-6283

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-076 | minor |
| AC4 | F-072 | minor |
| AC6 | F-010 | blocker |

### SIMPL-6284

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-032 | major |
| AC2 | F-010, F-072, F-083 | blocker |

### SIMPL-6362

| AC | Findings | Severity |
|---|---|---|
| (story) | F-047 | major |
| AC1 | F-006 | blocker |
| AC2 | F-006 | blocker |

### SIMPL-6364

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-017 | major |

### SIMPL-6620

| AC | Findings | Severity |
|---|---|---|
| (story) | F-030 | major |

### SIMPL-7923

| AC | Findings | Severity |
|---|---|---|
| AC6 | F-017, F-050 | major |

### SIMPL-7924

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-002, F-005 | blocker |
| AC2 | F-002 | blocker |
| AC3 | F-001 | blocker |
| AC4 | F-048 | major |

### SIMPL-7928

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-026 | major |
| AC3 | F-027 | major |
| AC4 | F-021 | major |

### SIMPL-7929

| AC | Findings | Severity |
|---|---|---|
| (story) | F-049 | major |
| AC5 | F-027, F-080 | major |
| AC6 | F-080 | minor |

### SIMPL-8226

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-006 | blocker |
| AC2 | F-006 | blocker |

### SIMPL-8228

| AC | Findings | Severity |
|---|---|---|
| AC6 | F-004 | blocker |

### SIMPL-8410

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-011 | blocker |
| AC2 | F-011 | blocker |
| AC3 | F-011 | blocker |

### SIMPL-8499

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-050 | major |

### SIMPL-8500

| AC | Findings | Severity |
|---|---|---|
| AC5 | F-050 | major |
| AC7 | F-050 | major |
| AC8 | F-017 | major |
| AC10 | F-023, F-050 | major |

### SIMPL-9745

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-007 | blocker |
| AC2 | F-011 | blocker |

### SIMPL-9746

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-007 | blocker |

### SIMPL-10115

| AC | Findings | Severity |
|---|---|---|
| (story) | F-051 | major |
| AC1 | F-023 | major |
| AC2 | F-008, F-019 | blocker |

### SIMPL-10510

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-080 | minor |

### SIMPL-10511

| AC | Findings | Severity |
|---|---|---|
| AC6 | F-050 | major |

### SIMPL-10611

| AC | Findings | Severity |
|---|---|---|
| (story) | F-014 | blocker |
| AC1 | F-005 | blocker |
| AC2 | F-019, F-070 | major |
| AC3 | F-006 | blocker |
| AC4 | F-006 | blocker |
| AC5 | F-005, F-006 | blocker |

### SIMPL-10820

| AC | Findings | Severity |
|---|---|---|
| (story) | F-052 | major |
| AC1 | F-002, F-005 | blocker |
| AC2 | F-002, F-006 | blocker |
| AC3 | F-002 | blocker |
| AC4 | F-001 | blocker |

### SIMPL-10821

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-002, F-032 | blocker |
| AC2 | F-001, F-027 | blocker |

### SIMPL-12206

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-006, F-023 | blocker |

### SIMPL-13256

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-010, F-076 | blocker |
| AC2 | F-076 | minor |

### SIMPL-15909

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-009 | blocker |
| AC2 | F-009 | blocker |
| AC3 | F-009 | blocker |

### SIMPL-18234

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-015 | major |

### SIMPL-18235

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-053 | major |
| AC4 | F-053 | major |
| AC5 | F-079 | minor |

### SIMPL-18603

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-009 | blocker |
| AC2 | F-009 | blocker |
| AC3 | F-009 | blocker |
| AC4 | F-009 | blocker |

### SIMPL-18671

| AC | Findings | Severity |
|---|---|---|
| (story) | F-054 | major |

### SIMPL-19809

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-053 | major |

### SIMPL-19832

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-015, F-018, F-055 | major |
| AC2 | F-055 | major |

### SIMPL-19833

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-018, F-055 | major |
| AC4 | F-055 | major |
| AC5 | F-055 | major |
| AC6 | F-008 | blocker |

### SIMPL-20243

| AC | Findings | Severity |
|---|---|---|
| AC4 | F-015 | major |
| AC6 | F-018 | major |

### SIMPL-20249

| AC | Findings | Severity |
|---|---|---|
| (story) | F-056 | major |
| AC1 | F-018, F-024 | major |
| AC2 | F-027 | major |
| AC4 | F-020 | major |
| AC5 | F-080 | minor |

### SIMPL-20251

| AC | Findings | Severity |
|---|---|---|
| (story) | F-057 | major |
| AC4 | F-020 | major |
| AC6 | F-020 | major |

### SIMPL-20517

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-058 | major |

### SIMPL-20519

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-080 | minor |
| AC3 | F-001 | blocker |
| AC4 | F-080 | minor |

### SIMPL-20532

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-058 | major |
| AC2 | F-059 | major |
| AC6 | F-059 | major |

### SIMPL-20596

| AC | Findings | Severity |
|---|---|---|
| AC5 | F-028 | major |

### SIMPL-20623

| AC | Findings | Severity |
|---|---|---|
| (story) | F-060 | major |
| AC2 | F-006 | blocker |
| AC5 | F-006 | blocker |

### SIMPL-20636

| AC | Findings | Severity |
|---|---|---|
| (story) | F-030 | major |

### SIMPL-21599

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-015 | major |

### SIMPL-21602

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-018, F-019, F-061, F-062 | major |
| AC5 | F-029 | major |
| AC6 | F-061 | major |
| AC8 | F-061 | major |

### SIMPL-21608

| AC | Findings | Severity |
|---|---|---|
| AC4 | F-029 | major |
| AC5 | F-029 | major |

### SIMPL-22405

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-007, F-024 | blocker |
| AC2 | F-024 | major |
| AC3 | F-007 | blocker |
| AC5 | F-020 | major |
| AC7 | F-044 | major |
| AC10 | F-020, F-028 | major |
| AC11 | F-028 | major |

### SIMPL-22676

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-029 | major |
| AC2 | F-029 | major |
| AC3 | F-077 | minor |

### SIMPL-22677

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-023, F-029 | major |
| AC1 | F-029 | major |

### SIMPL-22684

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-071 | minor |
| AC2 | F-009 | blocker |
| AC3 | F-071 | minor |
| AC4 | F-029 | major |
| AC5 | F-029 | major |

### SIMPL-22686

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-018, F-019, F-061, F-062 | major |
| AC3 | F-029 | major |
| AC4 | F-061 | major |

### SIMPL-22924

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-019, F-061, F-062 | major |

### SIMPL-23296

| AC | Findings | Severity |
|---|---|---|
| AC3 | F-018 | major |

### SIMPL-23304

| AC | Findings | Severity |
|---|---|---|
| AC3 | F-029 | major |
| AC4 | F-029 | major |

### SIMPL-23307

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-062, F-063 | major |

### SIMPL-24176

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-001 | blocker |

### SIMPL-24263

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-026, F-048 | major |
| AC2 | F-048 | major |

### SIMPL-24268

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-077 | minor |

### SIMPL-24269

| AC | Findings | Severity |
|---|---|---|
| (story) | F-064 | major |
| AC1 | F-018, F-019 | major |

### SIMPL-24286

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-011, F-063 | blocker |

### SIMPL-24290

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-022, F-025, F-041 | major |

### SIMPL-31016

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-077 | minor |

### SIMPL-31018

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-077 | minor |

### SIMPL-31019

| AC | Findings | Severity |
|---|---|---|
| AC3 | F-065 | major |

### SIMPL-31459

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-062 | major |

### SIMPL-31472

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-011 | blocker |

### SIMPL-31476

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-077 | minor |

### SIMPL-31514

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-081 | minor |
| AC3 | F-044 | major |

### SIMPL-31515

| AC | Findings | Severity |
|---|---|---|
| (story) | F-066 | major |
| AC4 | F-020, F-028 | major |
| AC5 | F-028 | major |

### SIMPL-31516

| AC | Findings | Severity |
|---|---|---|
| (story) | F-068 | major |
| AC1 | F-026, F-067 | major |
| AC4 | F-067 | major |

### SIMPL-32181

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-067 | major |
| AC2 | F-026, F-067 | major |
| AC3 | F-067 | major |

## Cross-story consistency (AC-C04)

| Id | Severity | Subject |
|---|---|---|
| F-002 | blocker | Submit success code: 200 (OpenAPI, SIMPL-7924/AC1) or 204 (SIMPL-6275, 7924/AC2, 10820, 10821) |
| F-006 | blocker | Rule outcome names ERROR, FAULT, REJECTED, REJECTION; OpenAPI has no ERROR |
| F-007 | blocker | Expiration unit: seconds (6248), milliseconds (OpenAPI), number plus HOUR, DAY, YEAR (22405) or HOURS, DAYS, YEARS (9745) or HOURS, DAYS (9746) |
| F-008 | blocker | Expiry rejects (6248) or deletes (19833/AC6) |
| F-009 | blocker | Five live registration forms with different fields, password rules and next page |
| F-010 | blocker | Statuses in which comments and documents are allowed, per role |
| F-027 | major | Error body: problem details, 'error field', 'title'; message casing |
| F-028 | major | Not-owned or unknown request: 400 (22405) or 403 and 404 (5236, 5152, 5193, 20596, 31515) |
| F-029 | major | One request per applicant (deprecated criteria still live) and landing page after login |
| F-031 | major | Administration dashboard access by T2IAA_M or NOTARY |
| F-032 | major | Creation form creates and submits (261, 5698) or only creates (6275, 10821, BP03A step 1) |
| F-033 | major | UI status labels ('accepted', 'in progress') vs the five API statuses |
| F-041 | major | Template endpoints closed to non-T2IAA_M (5114/AC6) vs applicant list (24290) |
| F-044 | major | Generic PATCH and DELETE (5236, 5693) vs field and status limits (22405, 31514) |
| F-046 | major | 401 for a missing role (6270/AC3) vs 403 elsewhere |
| F-053 | major | Empty applicationInstructions stored as empty (18235) vs field omitted (19809) |
| F-058 | major | eIDAS document type EIDAS_REMOTE_FETCH (20517) vs EIDAS (20532, OpenAPI) |
| F-062 | major | contactEmail required (31459, OpenAPI) vs earlier creation criteria without it |
| F-076 | minor | Hint names 'Request review', button is 'Request Revision' |
| F-077 | minor | Different routes for the same detail pages |
| F-078 | minor | Mime type typed (RFC 6838) or selected (RFC 2046) |
| F-082 | minor | 'Submit the documents for review' vs the Submit action of SIMPL-6284 |

Word pairs from `inventory-review.md` that proved harmless in context: NOTARY / Tier 2 authorization operator, T2IAA_M / Tier 2 authorization manager, onboarding procedure template / onboarding template, rejection cause / rejection reason, application instructions / onboarding instructions, Valid From / validSince and the other UI-label to API-field pairs of SIMPL-20250. Each story uses them for one role or object only. The pairs that matter are in the table above.

## 20a triage

| Code | Pointers | Real | Harmless | Example of a harmless hit |
|---|---|---|---|---|
| AC-S01 | 31 | 14 | 17 | SIMPL-6248/AC2: a plain list item, but the outcome 'automatically transitioned to the REJECTED state' is testable |
| AC-S02 | 98 | 20 | 78 | SIMPL-4650/AC2: goes from Given to 'I should see a list of the documents requested'; the missing When does not hide the outcome |
| AC-S03 | 187 | 26 | 161 | SIMPL-271/AC1: no Then keyword, but the outcome follows 'I should be redirected to the keycloak login page' |
| AC-S04 | 52 | 0 | 52 | SIMPL-7928/AC4: the And after When is a condition on the same call ('the request body structure or format is invalid'), not a second action |
| AC-S05 | 1 | 0 | 1 | SIMPL-22676/AC2: six visible items on one page, each checkable |
| AC-S08 | 1 | 1 | 0 | (none) |
| AC-S12 | 6 | 0 | 6 | SIMPL-275/AC3 vs AC2: ascending vs descending sort, both needed |
| AC-W01 | 41 | 12 | 29 | SIMPL-8228/AC1: 'some default identity attributes' sets up a Given |
| AC-W03 | 118 | 1 | 117 | SIMPL-259/AC1: 'should' introduces the expected outcome, as in most criteria of this component |
| AC-W05 | 6 | 3 | 3 | SIMPL-8226/AC1: 'Retry Failed Rules' is a button label, not a limit |
| **Total** | **541** | **77** | **464** | |

Most structural hits are harmless because the source writes outcomes after ', I should' or ', the system should' instead of a Then keyword (step 12b already records this). The real structural hits are the list items without any outcome: SIMPL-246, 255, 256, 2815 and 3910, plus SIMPL-259/AC2 and SIMPL-20623/AC5.

## Coverage

- **Most findings:** SIMPL-6275 and SIMPL-20249 (6 each), then SIMPL-5504, 6270, 6248, 10611, 10820 and 22405 (5 each). These are the lifecycle and eIDAS operations, where the error paths and state rules carry most of the open questions.
- **Fewest findings:** 16 stories have none (listed under Per story). 43 stories have one, most of them small UI improvements with a single concrete outcome.
- **Operations no criterion covers** (from `links.json`, as a reminder): `GET /info/version`, `GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}`, `PATCH /onboardingStatus/{onboardingStatusId}`, `GET /onboardingStatus`, `DELETE /onboardingRequests/{onboardingRequestId}/documents/{documentId}`, `GET /mimeTypes/supported`. `DELETE /user` has links but no criterion that defines its behaviour (F-068).
- **Process requirements no criterion covers:** BP03A.02, .04, .06, .07, .08, .10, .11 and BP3A.4.1 to BP3A.4.7. Monetisation (BP03A.02, .04) and credential issuance (BP3A.4) have no criterion. The credential part touches F-035 (SIMPL-4637 CSR and credential download), and approval side effects are F-070.
