# Spec feedback: Offboarding

Step 29 of the spec factory, assembled on 06 Dec 2026 by `spec-factory/pipeline/build_feedback.py` (engine bba3ff1). For the owners of the stories, the API definitions, the CDMs and the business process. Every point cites the ids it is about and the question that needs an answer; the full evidence is in the linked files.

**What this is.** An automated reading of the published specifications, as a builder would read them, before anything is built. A finding says where two careful readers would build different things, or where a builder would have to guess. It is not a judgement on the people who wrote the specs: most points are normal for specifications written by several teams over time.

## In short

- **Input:** 31 stories with 358 live acceptance criteria, 22 API operations, 9 business process requirements, and the CDMs of each API.
- **Findings:** 24: **2 to decide before building**, 14 to confirm, 8 small.
- **Mechanical checks:** 30 hits on the acceptance criteria and 4 on the API and CDM names; the agents triaged them, and the real ones are part of the findings above.
- **Coverage:** 43 of 358 criteria link to no operation and no process requirement; 0 of 22 operations and 0 of 9 process requirements have no criterion.

## Decide first

The blockers. A builder or tester cannot proceed on these without a decision, and two builders would decide differently.

### Scope

**F-001** (AC-C06). 122 of the 322 criteria describe behaviour of neighbour components (Identity Provider, Catalogue, Contract Manager, Onboarding, Users and Roles) and one (OFFB-1/AC4) the GA Tier 2 gateway. A one-component build cannot make them pass. Without a scope decision the test writer writes scenarios against stubs that only echo what the test set up, and the code writer may try to build parts of the neighbours.

- Where: cross: OFFB-13 to OFFB-17, OFFB-21 to OFFB-24, OFFB-28 to OFFB-30, OFFB-1/AC4
- Question: Which stories does the factory build, and how do the others take part in the run?
  - Option: Build the Offboarding service and its UI; neighbours as stubs that follow their stories
  - Option: Build the Offboarding service and every changed neighbour

### Other

**P-001** (OWA-API8). The Offboarding service must check that the agent's server certificate is one of the participant's credentials: 'its public key hash equals the credentialId'. The specs name the hash (sha384) and the encoding (multiformat base58btc) but not the exact function, and a full sha384 in base58btc does not fit the published maxLength of 64. A code writer and a test writer cannot compute the same value.

- Where: identityprovider-tier1-v2-offboarding-changes.yaml: CredentialId; ARCHITECTURE.md section 6 'Outbound calls to participant hosts' (AD-25)
- Question: How exactly does the Identity Provider derive credentialId from a public key (input bytes, hash, multihash prefix, length)?
  - Option: 'z' plus base58btc of SHA-384 over the DER SubjectPublicKeyInfo
  - Option: As published, once the Identity Provider owners give the function

## Terms to agree

The draft glossary ([`glossary.md`](./glossary.md)) has 15 terms: 12 already used the same way everywhere, 3 where the draft proposes one term among synonyms, and 0 where the sources disagree on the meaning. One agreed term per concept, used the same way in the stories, the API and the CDM, removes a large part of the findings above.

## To confirm

The majors: the build can proceed on a sensible default, but the default should be confirmed.

| Id | Theme | Where | Finding | Question |
|---|---|---|---|---|
| F-002 | Behaviour and interactions | cross: OFFB-1/AC2, OFFB-9/AC2, OFFB-10/AC1, OFFB-26/AC1 | Criteria of built stories also check the neighbour's state after the call (participant OFFBOARDED in the Identity Provider, credentials REVOKED, account disabled). With stubs, that state exists only as the calls the Offboarding service sent. The criteria do not say how such a Then is observed. | How does a black-box test observe a neighbour's state in a build where the neighbour is a stub? |
| F-004 | Behaviour and interactions | cross: OFFB-4/AC5, OFFB-4/AC6, OFFB-11 (recovered attempts, AD-24), OFFB-12/AC4 | Some criteria start from a crashed instance or an unavailable Kafka. A black-box suite needs a defined way to cause these faults; the criteria do not give one. | How may the tests stop and start the backend and Kafka? |
| F-005 | Behaviour and interactions | OFFB-2/AC8 | The alert on repeated 403 answers is raised by an alert rule in central monitoring, outside the component. The build can only expose what the rule reads. | What does the component itself provide for the alert, so a test can check it? |
| F-006 | Behaviour and interactions | cross: OFFB-18, OFFB-19, OFFB-20, OFFB-27 | The UI stories change the existing Identity Provider frontend. Its layout and existing texts are not in the input (U1, open). A build of the Offboarding UI has no existing frontend to change. | What does the build show as the participant list, and with which layout? |
| F-007 | Behaviour and interactions | OFFB-23/AC2, OFFB-23/AC3 | The connector's negotiation state names are open with the contract owners (C1). The Contract Manager is a stub in this build, so the stub needs a defined reading of 'active negotiation'. | Which reading does the Contract Manager stub follow until C1 is answered? |
| F-010 | Behaviour and interactions | cross | The same behaviour is written in several places (story notes, criteria, ARCHITECTURE.md mechanisms, the OpenAPI files, SCREENS and texts.json), refined in rounds with 'refined by' notes. No order is stated for the rare case where two of them still differ. | Which source wins when they differ? |
| F-011 | Behaviour and interactions | OFFB-23 (expired agreements) | Whether an expired agreement counts as active is open (C2): the Contract Manager has no status EXPIRED. The stub needs one reading. | Which reading does the build follow until C2 is answered? |
| F-012 | Behaviour and interactions | OFFB-6, OFFB-21 (catalogue count) | Whether the Catalogue counts by issuer or by the participant id claim is open with the catalogue owners (O3). The Catalogue is a stub here; the Offboarding service calls it by participant id either way. | Which reading does the build follow until O3 is answered? |
| F-014 | Behaviour and interactions | OFFB-30, OFFB-5 (agents without the active contract check) | Who rolls out the active contract check on every participant agent is open (O5). Until a participant runs it, its check is NOT_POSSIBLE. The build needs a defined answer of an agent without the operation. | How does an agent without the check answer in the build? |
| D-001 | Entities, identities and states | offboarding-be, identity-provider, catalogue, contract-manager | No CDM is in the input; the architecture gives a conceptual model (section 7) and says the full CDM is delivered with the OpenAPI (A20). The writers need to know which model to use for names. | Which model holds the domain names for the build? |
| F-003 | Error cases and testability | cross: OFFB-4/AC5 to AC7, OFFB-7/AC1, AC9, AC10, OFFB-12/AC4, OFFB-25/AC1, AC6, OFFB-18/AC8, OFFB-19/AC15 | Timing criteria name real durations: 10 s call timeout, waits of 1 and 2 s, checks end at 30 s, the call at 60 s, a lock of 120 s, 30 s for a queued e-mail, 75 s in the UI, and 3 working days for a forced request. Most can be tested in real time; 3 working days cannot. The specs do not say which values are configuration. | Which durations are configuration, and how does the test environment reach the expiry of a forced request? |
| P-002 | API guidelines and coverage | Onboarding I14: GET /v1/participants/{participantId}/tier1Users (getParticipantTier1Users) | OFFB-10 and OFFB-28 name an Onboarding operation that no OpenAPI file has. ARCHITECTURE.md section 6 gives its answer shape in prose (participantId, userIds, recordedBy). The stub needs one shape and the answer for a participant without ids. | What exactly does the stub answer, also for a participant without recorded ids? |
| B-001 | Business process flow | BP-OB.08, BP-OB.09 (forced variant) | A forced request lapses after 3 working days (Monday to Friday). The process does not say in which time zone the working days are counted, nor whether public holidays count. | Time zone and holidays for the 3 working days? |
| P-005 | Other | offboarding-v1.yaml servers; ARCHITECTURE.md section 6 'Role and tokens' | The service tokens (scopes participant:read, participant:offboard, resourceDescription:read, user:disable, tier1Users:read) and the token exchange for I5 and I6 (O6 assumed) need a realm set up for them; the server URL https://localhost:8090/v1 is an example. Two writers need the same realm, clients, scopes and base path. | Which realm, clients, scopes, users and ports does the build use? |

The 8 minor findings (wording, numbering, duplicates) are in [`ac-findings.json`](./ac-findings.json) and [`domain-findings.json`](./domain-findings.json).

## Coverage

From the links between criteria, operations and process requirements (step 12b, [`../inventory/inventory-review.md`](../inventory/inventory-review.md)). A gap is not always wrong, but each one is a place where the specs do not say how the parts connect.

- Operations with no criterion (0): none
- Process requirements with no criterion (0): none
- Criteria with no operation and no process requirement: 43, listed in the review.

## The data models (CDMs)

| API | CDM | Register status | Approved | Branch |
|---|---|---|---|---|

See [`cdm/README.md`](../../../cdm/README.md) for the state of the CDM register as a whole.

## How this was made

| Step | What | File |
|---|---|---|
| 12 | every story, criterion, operation and process requirement with a stable id, and the links between them | [`../inventory/`](../inventory/inventory.md) |
| 20a, 20b | the acceptance criteria: structure and wording (script), then completeness, testability, ambiguity, consistency and correctness (agent) | [`ac-checks.md`](./ac-checks.md), [`ac-review.md`](./ac-review.md) |
| 21a, 21b | the API definitions against the API, security and OWASP rules, and the coverage between operations and stories | [`api-checks.md`](./api-checks.md), [`api-review.md`](./api-review.md) |
| 22a, 22b | the business process as a flow: coverage, order against the decided states, hand-overs between parties, failure paths | [`bp-checks.md`](./bp-checks.md), [`bp-review.md`](./bp-review.md) |
| 23a, 23b | the domain language: API against CDM against the stories, by the `DDD-` and CDM rules; the draft glossary | [`domain-checks.md`](./domain-checks.md), [`domain-review.md`](./domain-review.md) |

The agents worked only from the published specs and each other's output, not from code or earlier builds. Their findings were not checked one by one by a person; treat each as a well-argued question, not a verdict.

