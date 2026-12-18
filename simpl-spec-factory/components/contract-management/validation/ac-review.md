# AC review (step 20b): contract-management

Judgement checks over the 141 live acceptance criteria of 25 stories, on the input set of 2026-12-18. Inputs read: `specs/`, `inventory/`, `validation/ac-checks.*`, the engine rules and the step 20 brief. Findings are in [`ac-findings.json`](./ac-findings.json).

## Summary

69 findings: 22 blocker, 41 major, 6 minor.

| Check | Blocker | Major | Minor | Total |
|---|---|---|---|---|
| AC-C01 | 0 | 9 | 0 | 9 |
| AC-C02 | 6 | 4 | 2 | 12 |
| AC-C03 | 4 | 13 | 3 | 20 |
| AC-C04 | 4 | 4 | 1 | 9 |
| AC-C05 | 6 | 1 | 0 | 7 |
| AC-C06 | 0 | 3 | 0 | 3 |
| AC-C07 | 2 | 7 | 0 | 9 |
| **Total** | 22 | 41 | 6 | 69 |

### The 5 findings with the most impact on a build

1. **F-039** (AC-C05, blocker, `cross: SIMPL-31053, SIMPL-31076, SIMPL-31115, SIMPL-31116, SIMPL-31117, SIMPL-31118`): Revocation, suspension, reactivation and termination have no operation in any OpenAPI, no event contract and no business process (BP11 is not published). Each success case says the change 'is forwarded to the counter-Party', and the counter-Party sees a new status, but the channel, message and the statuses Active, Suspended, Revoked are not in any schema.
1. **F-056** (AC-C04, blocker, `cross: SIMPL-21924/AC2, SIMPL-30959/AC1, SIMPL-30960/AC1, SIMPL-32505/AC2, SIMPL-19934/AC1, SIMPL-34633/AC1, SIMPL-35692/AC4`): The same objects carry different status names with no mapping. Offer: 'In progress' (SIMPL-21924), 'Pending' with process status 'Accepted' (SIMPL-32505), 'pending' (SIMPL-35692), CREATED/ACCEPTED/REJECTED/TERMINATED (contract-ui-be), CREATED/APPROVED/REJECTED (contract-manager-be). Contract: Active, Suspended, Terminated, Revoked (UI stories), 'Finalized' (SIMPL-19934), INITIATED to TERMINATED (contract-manager-be, SIMPL-34633). Process status is written 'pending revocation' and 'Pending revocation'.
1. **F-033** (AC-C05, blocker, `cross: SIMPL-30959/AC1, SIMPL-30960/AC1`): The overview and details list fields, statuses, process statuses and filters that the contract-ui-be API does not offer. GET /contractOffers has no parameters and returns contractNegotiationId, humanReadableData, contractData, hashData, status, createdDate, lastUpdatedDate. There is no resource name, Consumer or Provider name, resource description ID, process status or expiration date, and status values are CREATED, ACCEPTED, REJECTED, TERMINATED.
1. **F-013** (AC-C02, blocker, `cross: SIMPL-19933/AC1, AC10; SIMPL-21948/AC1, AC10; SIMPL-35994/AC3, AC12`): The validation result is to be 'verified through persisted backend state ... logs or related contract details', and no operation in the OpenAPI returns a validation result or rejection reason. The stories also say there is no validation API, while contract-manager-be has PUT /verifications/{contractNegotiationId} ('Verify a Verifiable Credential request and provide response in async way'). The trigger and the oracle are both open.
1. **F-068** (AC-C07, blocker, `cross: component (contract-ui-be, contract-manager-be, all UI stories)`): Both APIs use one shared API key, while the UI stories speak of an authenticated user with roles and 'my usage contracts'. Nothing says how the user identity and role reach the backend, or which check stops one participant's user reading or deciding another's offer by contractNegotiationId. contract-ui-be lists 403 without a rule (OWA-API1, OWA-API5, OWT-A01).

## Blockers

Step 30 must decide each of these, or mark it as accepted risk.

- **F-001** `SIMPL-19824` (AC-C02): Which endpoint receives the search result, and what exact payload means 'no contract found' and 'active contract exists'?
- **F-005** `SIMPL-19829/AC1` (AC-C02): What fields make up the machine-readable offer, which endpoint receives it, and is the 201 body only the ConfirmationResponse?
- **F-008** `SIMPL-19927` (AC-C04): Which artefact does the Consumer side store in the wallet (its own signature VC, the fully signed contract, or both), when, and is it automatic or a user action?
- **F-009** `cross: SIMPL-19927/AC1, SIMPL-19938/AC1` (AC-C02): What does a tester check to pass 'stored securely' (which wallet call, which retrieval operation, which roles may read)?
- **F-010** `cross: SIMPL-19927/AC2, AC3, AC4; SIMPL-19938/AC2, AC3, AC4` (AC-C03): What does the system do when the wallet cannot store the contract: prompt a user for another location (which one, through which UI), or fail the step and retry?
- **F-013** `cross: SIMPL-19933/AC1, AC10; SIMPL-21948/AC1, AC10; SIMPL-35994/AC3, AC12` (AC-C02): Which inbound call or event triggers validation (is it PUT /verifications/{contractNegotiationId}?), and through which interface can a test read the validation result and rejection reason?
- **F-014** `cross: SIMPL-19933/AC1, AC8; SIMPL-21948/AC1, AC8; SIMPL-35994/AC3, AC10` (AC-C02): Which status does the negotiation or contract take after a successful and after a failed validation, on each side?
- **F-020** `SIMPL-19934/AC1` (AC-C05): Which operation does AC1 test, does it answer 200 or 201, and does it return FINALIZED synchronously or FINALIZING with FINALIZED later?
- **F-022** `SIMPL-21924` (AC-C04): When the request is sent, what does the user see at once, which status is stored ('In progress', 'Pending' or CREATED), and where and how do access-policy and duplicate-contract failures appear?
- **F-024** `SIMPL-21928` (AC-C02): Which state means 'ready for signing' and 'signed', where is the signing result visible, which status code rejects an unauthorised trigger, and is SIMPL-21928 tested through SIMPL-35660's PATCH call?
- **F-025** `SIMPL-21966` (AC-C03): Where does the Provider side get the Consumer's email address, and what are the topic name and EmailNotification schema to publish?
- **F-029** `SIMPL-28846` (AC-C05): What is the upload operation (path, method, request and response), which MIME types are accepted, and what is the maximum file size?
- **F-033** `cross: SIMPL-30959/AC1, SIMPL-30960/AC1` (AC-C05): Which backend operation feeds the overview and details, where do the missing fields come from, and are filters applied in the backend or in the browser?
- **F-037** `SIMPL-31047` (AC-C05): Where does the contract manager get the consent assertion status and link, what URL does the redirect use, and how does a change flow back (event, poll, reload)?
- **F-039** `cross: SIMPL-31053, SIMPL-31076, SIMPL-31115, SIMPL-31116, SIMPL-31117, SIMPL-31118` (AC-C05): Which operations and which cross-party message (connector, Kafka, REST) carry the lifecycle actions, and where are the statuses Active, Suspended, Revoked and the process statuses stored?
- **F-040** `cross: SIMPL-31053/AC7, SIMPL-31076/AC9, SIMPL-31115/AC7, SIMPL-31116/AC7, SIMPL-31117/AC6, SIMPL-31118/AC7` (AC-C03): Does a CONTRACT_READ-only user see the lifecycle actions, and must the backend reject a lifecycle call without CONTRACT_WRITE (with 403)?
- **F-041** `cross: SIMPL-31116/AC3, SIMPL-31117/AC1, AC4` (AC-C04): May the Provider reactivate a contract in 'Suspended / Pending reactivation', and can the Provider reject a reactivation request?
- **F-047** `SIMPL-34633` (AC-C05): What is the response schema of GET /reporting/contractStatistics, and may the feature-branch definition be added to the input set?
- **F-051** `SIMPL-35692` (AC-C03): Which stored statuses does the scheduler terminate (CREATED only, or CREATED and ACCEPTED), and what does 'finalised' map to?
- **F-056** `cross: SIMPL-21924/AC2, SIMPL-30959/AC1, SIMPL-30960/AC1, SIMPL-32505/AC2, SIMPL-19934/AC1, SIMPL-34633/AC1, SIMPL-35692/AC4` (AC-C04): What is the single status model (offer status, contract status, process status) and how does each UI label map to the API enum values?
- **F-065** `cross: SIMPL-19927, SIMPL-19933, SIMPL-19938, SIMPL-21948, SIMPL-28846, SIMPL-35660` (AC-C07): What are the VC and proof format, the DID methods, the trust anchors and revocation source, and the hash algorithm of ContractOffer.hash?
- **F-068** `cross: component (contract-ui-be, contract-manager-be, all UI stories)` (AC-C07): Does the UI backend receive and check the end user's token and role per call, and which ownership rule applies to each contractNegotiationId?

## Per story

`(story)` marks a finding at story level or a cross finding that names the story without single ACs. Severity is the highest of the listed findings.

### SIMPL-19824

| AC | Findings | Severity |
|---|---|---|
| (story) | F-004, F-060, F-069 | major |
| AC1 | F-001, F-002 | blocker |
| AC2 | F-001, F-002 | blocker |
| AC3 | F-002 | major |
| AC6 | F-003 | major |

No finding on: AC4, AC5.

### SIMPL-19829

| AC | Findings | Severity |
|---|---|---|
| (story) | F-004, F-069 | major |
| AC1 | F-005, F-007 | blocker |
| AC2 | F-006 | major |
| AC6 | F-007 | major |

No finding on: AC3, AC4, AC5.

### SIMPL-19927

| AC | Findings | Severity |
|---|---|---|
| (story) | F-065 | blocker |
| AC1 | F-008, F-009 | blocker |
| AC2 | F-008, F-010 | blocker |
| AC3 | F-008, F-010 | blocker |
| AC4 | F-008, F-010 | blocker |

### SIMPL-19933

| AC | Findings | Severity |
|---|---|---|
| (story) | F-019, F-065 | blocker |
| AC1 | F-013, F-014, F-016 | blocker |
| AC2 | F-012, F-015 | major |
| AC3 | F-012, F-015 | major |
| AC4 | F-012, F-015, F-016 | major |
| AC5 | F-012, F-015 | major |
| AC6 | F-012, F-015 | major |
| AC7 | F-017 | major |
| AC8 | F-014, F-018 | blocker |
| AC9 | F-012, F-015 | major |
| AC10 | F-013 | blocker |

### SIMPL-19934

| AC | Findings | Severity |
|---|---|---|
| (story) | F-019, F-056, F-059 | blocker |
| AC1 | F-020 | blocker |
| AC2 | F-021 | major |

### SIMPL-19938

| AC | Findings | Severity |
|---|---|---|
| (story) | F-065 | blocker |
| AC1 | F-009, F-011 | blocker |
| AC2 | F-010 | blocker |
| AC3 | F-010 | blocker |
| AC4 | F-010 | blocker |

### SIMPL-21924

| AC | Findings | Severity |
|---|---|---|
| (story) | F-056, F-058, F-060, F-067 | blocker |
| AC1 | F-023 | major |
| AC2 | F-022 | blocker |
| AC3 | F-022, F-023 | blocker |
| AC4 | F-022, F-023 | blocker |

### SIMPL-21928

| AC | Findings | Severity |
|---|---|---|
| (story) | F-059, F-060 | major |
| AC1 | F-024 | blocker |
| AC2 | F-024 | blocker |
| AC3 | F-024 | blocker |
| AC4 | F-024 | blocker |

### SIMPL-21948

| AC | Findings | Severity |
|---|---|---|
| (story) | F-019, F-065 | blocker |
| AC1 | F-013, F-014, F-016 | blocker |
| AC2 | F-015 | major |
| AC3 | F-015 | major |
| AC4 | F-015, F-016 | major |
| AC5 | F-015 | major |
| AC6 | F-015 | major |
| AC7 | F-017 | major |
| AC8 | F-014, F-018 | blocker |
| AC9 | F-015 | major |
| AC10 | F-013 | blocker |

### SIMPL-21966

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-025, F-026 | blocker |
| AC2 | F-025 | blocker |
| AC5 | F-027 | major |
| AC6 | F-028 | minor |

No finding on: AC3, AC4.

### SIMPL-28846

| AC | Findings | Severity |
|---|---|---|
| (story) | F-032, F-063, F-065, F-066, F-067 | blocker |
| AC1 | F-029 | blocker |
| AC2 | F-029 | blocker |
| AC3 | F-029, F-030 | blocker |
| AC4 | F-030 | major |
| AC5 | F-030 | major |
| AC6 | F-031 | major |

### SIMPL-30959

| AC | Findings | Severity |
|---|---|---|
| (story) | F-056, F-058, F-067 | blocker |
| AC1 | F-033, F-035 | blocker |
| AC2 | F-035 | major |
| AC3 | F-034 | major |

### SIMPL-30960

| AC | Findings | Severity |
|---|---|---|
| (story) | F-056, F-058, F-066 | blocker |
| AC1 | F-033, F-036 | blocker |

### SIMPL-31047

| AC | Findings | Severity |
|---|---|---|
| (story) | F-058 | major |
| AC1 | F-037, F-038 | blocker |
| AC2 | F-037 | blocker |
| AC3 | F-037 | blocker |
| AC4 | F-037 | blocker |

### SIMPL-31053

| AC | Findings | Severity |
|---|---|---|
| (story) | F-058, F-063, F-067 | major |
| AC3 | F-039 | blocker |
| AC5 | F-039 | blocker |
| AC7 | F-040 | blocker |

No finding on: AC1, AC2, AC4, AC6.

### SIMPL-31076

| AC | Findings | Severity |
|---|---|---|
| (story) | F-066 | major |
| AC2 | F-039, F-045 | blocker |
| AC3 | F-039, F-045 | blocker |
| AC4 | F-039, F-044 | blocker |
| AC5 | F-039, F-044 | blocker |
| AC9 | F-040 | blocker |

No finding on: AC1, AC6, AC7, AC8.

### SIMPL-31115

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-039 | blocker |
| AC3 | F-039, F-043 | blocker |
| AC7 | F-040 | blocker |

No finding on: AC1, AC4, AC5, AC6.

### SIMPL-31116

| AC | Findings | Severity |
|---|---|---|
| AC2 | F-039 | blocker |
| AC3 | F-039, F-041 | blocker |
| AC7 | F-040 | blocker |

No finding on: AC1, AC4, AC5, AC6.

### SIMPL-31117

| AC | Findings | Severity |
|---|---|---|
| AC1 | F-041 | blocker |
| AC2 | F-039 | blocker |
| AC3 | F-039 | blocker |
| AC4 | F-041 | blocker |
| AC6 | F-040 | blocker |

No finding on: AC5.

### SIMPL-31118

| AC | Findings | Severity |
|---|---|---|
| (story) | F-063, F-067 | major |
| AC1 | F-042 | major |
| AC2 | F-039, F-042 | blocker |
| AC3 | F-039, F-043 | blocker |
| AC5 | F-042 | major |
| AC7 | F-040 | blocker |

No finding on: AC4, AC6.

### SIMPL-32505

| AC | Findings | Severity |
|---|---|---|
| (story) | F-056, F-057, F-058 | blocker |
| AC2 | F-046 | major |
| AC4 | F-046 | major |

No finding on: AC1, AC3.

### SIMPL-34633

| AC | Findings | Severity |
|---|---|---|
| (story) | F-056 | blocker |
| AC1 | F-047, F-048 | blocker |
| AC2 | F-047 | blocker |
| AC3 | F-047, F-048 | blocker |
| AC4 | F-047 | blocker |

### SIMPL-35660

| AC | Findings | Severity |
|---|---|---|
| (story) | F-057, F-059, F-060, F-063, F-065 | blocker |
| AC1 | F-049, F-050 | major |
| AC2 | F-050 | major |
| AC3 | F-049, F-050 | major |

### SIMPL-35692

| AC | Findings | Severity |
|---|---|---|
| (story) | F-056, F-057, F-063 | blocker |
| AC1 | F-046, F-051, F-052, F-053 | blocker |
| AC2 | F-051, F-053 | blocker |
| AC3 | F-051 | blocker |

No finding on: AC4.

### SIMPL-35994

| AC | Findings | Severity |
|---|---|---|
| (story) | F-054 | major |
| AC3 | F-013, F-014, F-016 | blocker |
| AC4 | F-015 | major |
| AC5 | F-015 | major |
| AC6 | F-015, F-016 | major |
| AC7 | F-015 | major |
| AC8 | F-015 | major |
| AC9 | F-017 | major |
| AC10 | F-014, F-018 | blocker |
| AC11 | F-015 | major |
| AC12 | F-013 | blocker |
| AC13 | F-055 | major |

No finding on: AC1, AC2.

## Cross-story (AC-C04)

- **F-008** (blocker) `SIMPL-19927`: The story makes storage a Consumer action after the Provider has signed, with an error dialog to the user. SIMPL-35660 makes storage an automatic backend step at Consumer signing ('Store the VC in the wallet service'), and BP07.07 places the Consumer store before Provider validation (BP07.08). Two builders would store different artefacts at different moments. Question: Which artefact does the Consumer side store in the wallet (its own signature VC, the fully signed contract, or both), when, and is it automatic or a user action?
- **F-022** (blocker) `SIMPL-21924`: AC2 shows 'the result of the positive validation' at once and creates a contract with status 'In progress', while the Technical Description disables polling and leaves the outcome to the later signing flow. 'In progress' appears in no other story or API (SIMPL-30959 uses 'Pending', contract-ui-be uses CREATED). AC3 and AC4 show specific error messages in the Catalogue UI, while SIMPL-35994/AC2 shows one generic 'Failed' sentence for the same policy failure. Question: When the request is sent, what does the user see at once, which status is stored ('In progress', 'Pending' or CREATED), and where and how do access-policy and duplicate-contract failures appear?
- **F-041** (blocker) `cross: SIMPL-31116/AC3, SIMPL-31117/AC1, AC4`: After a Consumer requests reactivation, the Provider sees 'Suspended' with process status 'Pending reactivation'. SIMPL-31117 offers the reactivate action only for 'Suspended' with process status 'Empty' and hides it otherwise. So a requested reactivation can never be granted, and no criterion lets the Provider accept or reject the request. Question: May the Provider reactivate a contract in 'Suspended / Pending reactivation', and can the Provider reject a reactivation request?
- **F-048** (major) `SIMPL-34633`: The statistics group 'usage contracts' by INITIATED to TERMINATED, which are negotiation statuses; the lifecycle statuses Active, Suspended, Revoked of the UI stories are absent. AC3 needs an API key 'without authorisation', but the security scheme is a single key with no scopes. Question: Should the statistics also count lifecycle statuses (Active, Suspended, Revoked), and how is an API key's permission for statistics configured?
- **F-056** (blocker) `cross: SIMPL-21924/AC2, SIMPL-30959/AC1, SIMPL-30960/AC1, SIMPL-32505/AC2, SIMPL-19934/AC1, SIMPL-34633/AC1, SIMPL-35692/AC4`: The same objects carry different status names with no mapping. Offer: 'In progress' (SIMPL-21924), 'Pending' with process status 'Accepted' (SIMPL-32505), 'pending' (SIMPL-35692), CREATED/ACCEPTED/REJECTED/TERMINATED (contract-ui-be), CREATED/APPROVED/REJECTED (contract-manager-be). Contract: Active, Suspended, Terminated, Revoked (UI stories), 'Finalized' (SIMPL-19934), INITIATED to TERMINATED (contract-manager-be, SIMPL-34633). Process status is written 'pending revocation' and 'Pending revocation'. Question: What is the single status model (offer status, contract status, process status) and how does each UI label map to the API enum values?
- **F-057** (major) `cross: SIMPL-35660/AC1, AC3; SIMPL-35692/AC1; SIMPL-32505/AC2`: The accept and reject decision uses three spellings and two methods: contract-ui-be PATCH with ACCEPTED or REJECTED, contract-manager-be PATCH with accept or reject and an offer status APPROVED, and flow.puml with POST .../accept and .../reject. Question: Confirm that the UI backend maps ACCEPTED to accept and REJECTED to reject on PATCH, that APPROVED means accepted, and that flow.puml's POST is outdated.
- **F-058** (major) `cross: SIMPL-21924, SIMPL-30959, SIMPL-30960, SIMPL-31047, SIMPL-32505, SIMPL-31053`: The role needed for the contract UI has five names: 'role authorising catalogue search and contract management', 'role authorising contract management', 'role authorising the management of usage contracts', '... and consent', and CONTRACT_WRITE / CONTRACT_READ. Only the lifecycle stories name a role. Question: Which role names apply to viewing, accepting, consent and lifecycle actions?
- **F-059** (major) `cross: SIMPL-19934, SIMPL-21928, SIMPL-35660`: Three stories describe the signing chain differently: the Provider has the VC Issuer create an 'unsigned Signature VC' that the signer then signs; the Consumer signs the data with the Signer Service and then creates the VC; and SIMPL-21928 forbids assuming an unsigned VC. Question: Is the signing order the same on both sides, and is the 'Digital Signature Service' the 'Signer Service'?
- **F-060** (minor) `cross: SIMPL-21924/AC1 to AC4, SIMPL-19824, SIMPL-21928, SIMPL-35660`: Actor names drift: the SIMPL-21924 headings say 'A Provider requests' for a Consumer action, and the Consumer is also 'Consumer end user', 'Consumer user' and 'Consumer User'. Question: Can the SIMPL-21924 headings say Consumer, and one Consumer term be used throughout?

## 20a triage

44 hits (43 pointers, 1 info): 19 real, 25 harmless.

| Code | Hits | Real | Harmless | Example of a harmless hit |
|---|---|---|---|---|
| AC-S04 | 22 | 2 | 20 | SIMPL-31115/AC2: click, choose action, give a reason is one user action in steps, not two actions |
| AC-S05 | 2 | 2 | 0 | (none; SIMPL-19824/AC1 and AC2 are part of F-001) |
| AC-S10 | 1 | 0 | 1 | SIMPL-30959/AC1: the note "filters are combined with AND logic" clarifies the Then |
| AC-S12 | 3 | 1 | 2 | SIMPL-31053/AC7 vs AC1: the role differs, which is the point of AC7 |
| AC-W01 | 5 | 5 | 0 | (none; all "securely" and "clear" hits lack an oracle) |
| AC-W05 | 11 | 9 | 2 | SIMPL-35994/AC2: "retry" is in a fixed UI sentence, not a limit |

Per hit:

| 20a id | Code | Verdict | Finding or reason |
|---|---|---|---|
| SIMPL-19824/AC1 | AC-S05 | real | F-001 |
| SIMPL-19824/AC2 | AC-S05 | real | F-001 |
| SIMPL-19824/AC3 | AC-S04 | harmless | second When line is a request condition |
| SIMPL-19824/AC4 | AC-S04 | harmless | second When line is a request condition |
| SIMPL-19824/AC6 | AC-W05 | real | F-003 |
| SIMPL-19927/AC1 | AC-W01 | real | F-009 |
| SIMPL-19933/AC1 | AC-W05 | real | F-016 |
| SIMPL-19938/AC1.2 | AC-W01 | real | F-009 (the live criterion is labelled AC1 in the current inventory) |
| SIMPL-21924/AC2 | AC-S04 | harmless | the And lines are conditions (policy allowed, no contract yet) |
| SIMPL-21948/AC1 | AC-W05 | real | F-016 |
| SIMPL-21966/AC5 | AC-W05 | real | F-027 |
| SIMPL-28846/AC1 | AC-W05 | real | F-029 |
| SIMPL-28846/AC3 | AC-W05 | real | F-029 |
| SIMPL-28846/AC3 | AC-W01 | real | F-030 |
| SIMPL-28846/AC4 | AC-W01 | real | F-030 |
| SIMPL-28846/AC5 | AC-W01 | real | F-030 |
| SIMPL-31047/AC2 | AC-S04 | harmless | When repeats AC1's outcome as setup before the one action |
| SIMPL-31053/AC3, AC4, AC6 | AC-S04 | harmless | one UI action in steps |
| SIMPL-31053/AC7 | AC-S12 | harmless | role variant of AC1 on purpose |
| SIMPL-31076/AC2, AC3 | AC-S04 | real | F-045 (an outcome placed in the When) |
| SIMPL-31076/AC6, AC8 | AC-S04 | harmless | one UI action in steps |
| SIMPL-31076/AC9 | AC-S12 | harmless | role variant of AC1 on purpose |
| SIMPL-31076/AC5 | AC-S12 | real | F-044 |
| SIMPL-31115/AC2, AC4, AC6 | AC-S04 | harmless | one UI action in steps |
| SIMPL-31116/AC2, AC4, AC6 | AC-S04 | harmless | one UI action in steps |
| SIMPL-31117/AC2, AC5 | AC-S04 | harmless | one UI action in steps |
| SIMPL-31118/AC2, AC4, AC6 | AC-S04 | harmless | one UI action in steps |
| SIMPL-35692/AC1 | AC-W05 | real | F-053 (boundary at the timeout) |
| SIMPL-35692/AC2 | AC-W05 | real | F-053 |
| SIMPL-35692/AC3 | AC-W05 | harmless | the timeout value (default 7 days) is in the Given |
| SIMPL-35994/AC2 | AC-W05 | harmless | "retry" is part of a fixed message text |
| SIMPL-35994/AC3 | AC-W05 | real | F-016 |
| SIMPL-30959/AC1 | AC-S10 | harmless | note clarifies the filter logic |

## Coverage

- **Most findings:** SIMPL-19933 (9), SIMPL-21948, SIMPL-28846 and SIMPL-35994 (8 each), SIMPL-35660 and SIMPL-35692 (7 each). Most come from shared cross findings on asynchronous validation (F-013 to F-018) and from a missing API (F-029).
- **Fewest findings:** SIMPL-21928, SIMPL-31047, SIMPL-31115, SIMPL-31116, SIMPL-31117 and SIMPL-34633 (3 each). For the lifecycle stories this is because one cross blocker (F-039) covers most of what is open.
- **Links are out of date for this input set.** `links.json` holds 120 links made on the October set: 31 of its source ids are criteria of stories no longer in the set (for example SIMPL-21963, SIMPL-32511, SIMPL-35526), and 88 of the 141 live criteria have no link, including all of SIMPL-31053 to SIMPL-31118, SIMPL-34633 and SIMPL-35994. The lists below are therefore a reminder, not a coverage result; step 12b should be re-run on this set.
- **Operations with no criterion (from the links):** contract-manager-be `GET /agreements/{contractAgreementId}/file`, `POST /agreements/search`, `PUT /contractOffers/{contractNegotiationId}/update`, both `GET /health`, and all contract-consumption-adapter-be operations except `POST /contracts` (context only). `PUT /verifications/{contractNegotiationId}` is linked only through stories that left the set; see F-013.
- **Process requirements with no criterion (from the links):** BP7.3.2 (Provider provides the offer to the Consumer). The BP07.01 to BP07.12 steps and BP10.01 to BP10.05 are not linked by design (steps, not requirements). No lifecycle process (BP11) exists to link SIMPL-31053 to SIMPL-31118 to.
- **Named but absent:** `GET /reporting/contractStatistics` (SIMPL-34633, F-047), the EDC `/signed/...` endpoints (SIMPL-35660, SIMPL-35692), and the upload API of SIMPL-28846 (F-029).
