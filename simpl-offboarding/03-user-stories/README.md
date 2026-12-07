# Off-boarding a participant: user stories (step 3)

## Main story (epic OFFB-0)

**As a** Governance Authority,  
**I want** to off-board a participant,  
**so that** it can no longer take part in the data space.

**What that means:**

- the participant is marked **Offboarded** and shows as such in the participant list;
- its **credentials are revoked** and it cannot get new ones;
- its **accounts are disabled**, so its users cannot log in;
- **connectors refuse it**, so no new contracts and no data exchange;
- the **Catalogue refuses** its resource descriptions;
- it is **told by e-mail**, and every attempt is **on record**.

**Full epic:** [EPIC.md](EPIC.md), with the stories behind each outcome and all stories grouped by theme.

## About this step

**Format (7 Dec 2026):** each story is now three short lines (As a, I want, so that) in plain words; the full technical text of the former "I want" is kept word for word under `### How`, and the notes are a list under `### Notes`. Nothing in the requirements changed.

Status: **approved** by the product owner (4 Dec 2026), after S1 to S12 were answered and carried back into step 2. Written from the approved requirements and business process (`01-requirements/`) and the approved architecture (`02-architecture/`), in the story format of the Onboarding component. Acceptance criteria are step 4. Open points are in [QUESTIONS.md](QUESTIONS.md) (S1 to S12) with a proposed answer. Writing the acceptance criteria raised C1 to C26 (`04-acceptance-criteria/QUESTIONS.md`); the accepted answers C3 to C26 are carried into the stories as notes marked "step 4", and OFFB-14 is reworded (C14). C1 and C2 stay open with the contract owners. Designing the screens (step 5) raised U1 to U17 (`05-ux-ui/QUESTIONS.md`); the accepted answers U2 to U17 are carried into the stories as notes marked "step 5": OFFB-12 (the e-mail, U6, U11, U16), OFFB-19 (U4, U7, U14, U17), and OFFB-20, whose "As a" now includes read-only users (U13) and which now also covers the existing credential actions of a participant that is not Active (U8). U1 stays open. The validation of steps 1 to 5 ended in 11 decisions (`validation/DECISIONS.md`, 4 Dec 2026); they are carried into the stories as notes marked "validation" (OFFB-1, OFFB-2, OFFB-5, OFFB-6, OFFB-7, OFFB-9 to OFFB-13, OFFB-19, OFFB-21, OFFB-24; OFFB-9 and OFFB-10 reworded), and five stories were added: OFFB-25 to OFFB-27 for the forced off-boarding with four eyes (decision 3), OFFB-28 for Onboarding (decision 1) and OFFB-29 for Users and Roles (decision 2). Round 2 of the validation (the remaining majors and minors, 4 Dec 2026) is carried in as notes marked "validation round 2" (OFFB-1 to OFFB-5, OFFB-7, OFFB-9 to OFFB-17, OFFB-22, OFFB-23, OFFB-26, OFFB-29; OFFB-7, OFFB-9, OFFB-13, OFFB-15, OFFB-22, OFFB-23 and OFFB-29 reworded), and one story was added: OFFB-30, the enabler that puts the active contract check on every participant agent (M15, O5). Design choices of round 2 are V1 to V6 in `02-architecture/QUESTIONS.md`, accepted as proposed on 4 Dec 2026; the step 3 answers they refine (S2, S6, S7, S8) carry "refined by" notes in [QUESTIONS.md](QUESTIONS.md). The answers to factory run 1 (5 Dec 2026) added notes to OFFB-2, OFFB-3, OFFB-4, OFFB-5, OFFB-7, OFFB-9, OFFB-10, OFFB-11, OFFB-12, OFFB-13, OFFB-20, OFFB-25 and OFFB-26, and reworded the story text and a note of OFFB-29 (A27); no story was added or removed.

Roles: the Governance Authority Representative with role IATTR_M (the GA operator of step 1, A7 of step 2; for a forced off-boarding a second representative with the same role, OFFB-26), a read-only user of the participant list such as NOTARY (OFFB-20, U13), the Participant, and, for service to service behaviour, the calling system.

## Story index

| Key | Kind | Title | Component | Traces to |
|---|---|---|---|---|
| [OFFB-1](OFFB-1.md) | API | Governance Authority off-boards a participant whose checks all pass | Offboarding service (offboarding-be, new) | OB-R01, OB-R05, OB-R06, BP-OB.01, BP-OB.05, AD-01, AD-03, AD-05, AD-10, AD-12, AD-21, AD-23, I1, I3, I4, I5, I6, offboardParticipant, getParticipant, updateParticipantStatus |
| [OFFB-2](OFFB-2.md) | API | Only the Governance Authority role IATTR_M may off-board a participant | Offboarding service (offboarding-be, new) | OB-R11, OB-R13, BP-OB.01, AD-11, I1, offboardParticipant |
| [OFFB-3](OFFB-3.md) | API | Off-boarding is refused for an unknown participant, an offboarded participant or the governance authority | Offboarding service (offboarding-be, new) | OB-R01, OB-R06, OB-R15, BP-OB.01, AD-02, AD-17, I1, I3, offboardParticipant, getParticipant |
| [OFFB-4](OFFB-4.md) | API | Only one off-boarding attempt per participant runs at a time | Offboarding service (offboarding-be, new) | OB-R07, BP-OB.01, AD-16, I1, offboardParticipant |
| [OFFB-5](OFFB-5.md) | API | Offboarding service checks every agent of the participant for active contracts | Offboarding service (offboarding-be, new) | OB-R02, OB-R09, OB-R14, BP-OB.02, AD-07, AD-09, AD-18, AD-19, AD-20, I3, I10, offboardParticipant, getParticipant, getActiveContractSummary |
| [OFFB-6](OFFB-6.md) | API | Offboarding service checks a provider for active resource descriptions | Offboarding service (offboarding-be, new) | OB-R03, OB-R09, OB-R14, BP-OB.03, AD-08, AD-22, I3, I8, offboardParticipant, getParticipant, getActiveResourceDescriptionSummary |
| [OFFB-7](OFFB-7.md) | API | A check that cannot be performed stops the off-boarding | Offboarding service (offboarding-be, new) | OB-R08, BP-OB.02, BP-OB.03, BP-OB.04, AD-09, AD-25, I8, I10, offboardParticipant |
| [OFFB-8](OFFB-8.md) | API | Off-boarding stops and reports every failed check without changing anything | Offboarding service (offboarding-be, new) | OB-R04, OB-R08, OB-R13, BP-OB.04, AD-03, AD-10, I1, offboardParticipant |
| [OFFB-9](OFFB-9.md) | API | An interrupted off-boarding can be repeated until the participant is Offboarded | Offboarding service (offboarding-be, new) | OB-R05, OB-R07, BP-OB.05, AD-04, AD-05, AD-23, I1, I4, I5, I6, offboardParticipant, updateParticipantStatus |
| [OFFB-10](OFFB-10.md) | API | Offboarding service disables the participant's Tier 1 accounts on the governance authority agent | Offboarding service (offboarding-be, new) | OB-R05, OB-R06, OB-R07, BP-OB.05, AD-05, AD-21, I13, I14, getParticipantTier1Users, getUserById, updateUserById |
| [OFFB-11](OFFB-11.md) | API | Every off-boarding attempt is recorded and can be read back | Offboarding service (offboarding-be, new) | OB-R13, BP-OB.01, BP-OB.02, BP-OB.03, BP-OB.04, BP-OB.05, AD-10, AD-12, I1, I2, offboardParticipant, getOffboarding |
| [OFFB-12](OFFB-12.md) | API | Offboarded participant is told by e-mail | Offboarding service (offboarding-be, new) | OB-R12, BP-OB.06, BP-OB.07, AD-13, I3, I12, offboardParticipant, getOffboarding, getParticipant |
| [OFFB-13](OFFB-13.md) | API | Participant record carries a life-cycle status | Identity Provider (changed) | OB-R06, OB-R15, AD-02, AD-22, I3, I9, getParticipant, listParticipants, getParticipantStatus |
| [OFFB-14](OFFB-14.md) | API | Offboarding service changes the participant status | Identity Provider (changed) | OB-R05, OB-R06, OB-R07, OB-R15, BP-OB.05, AD-02, AD-04, I4, updateParticipantStatus |
| [OFFB-15](OFFB-15.md) | API | Identity Provider refuses new credentials for a participant that is not Active | Identity Provider (changed) | OB-R06, OB-R07, BP-OB.05, AD-06, I7, createCredential, updateParticipantCSR, updateCredential, createParticipantAutomaticRenewal, updateParticipantAutomaticRenewal, storeCSRFromParticipant, requestCredentialsRenewalForParticipant, updateCredentialFromParticipant |
| [OFFB-16](OFFB-16.md) | API | Identity Provider records each agent of a participant with its Tier 2 FQDN (deferred, ADR-002) | Identity Provider (changed) | OB-R02, OB-R08, BP-OB.02, AD-19, AD-25, I3, I7, getParticipant, updateParticipantCSR, storeCSRFromParticipant |
| [OFFB-17](OFFB-17.md) | API | Identity Provider fills in the agents of participants that already hold credentials (deferred, ADR-002) | Identity Provider (changed) | OB-R02, OB-R08, BP-OB.02, AD-19, I3, getParticipant |
| [OFFB-18](OFFB-18.md) | UI | Governance Authority starts the off-boarding of a participant from the participant list | Identity Provider frontend, participant list (changed) | OB-R01, OB-R11, OB-R15, BP-OB.01, AD-10, I1, offboardParticipant |
| [OFFB-19](OFFB-19.md) | UI | Governance Authority sees the result of an off-boarding attempt | Identity Provider frontend, participant list (changed) | OB-R04, OB-R07, OB-R08, BP-OB.04, BP-OB.05, AD-10, I1, I2, offboardParticipant, getOffboarding |
| [OFFB-20](OFFB-20.md) | UI | Participant list shows the status of each participant | Identity Provider frontend, participant list (changed) | OB-R06, OB-R07, OB-R15, AD-02, AD-06, I3, getParticipant, listParticipants |
| [OFFB-21](OFFB-21.md) | API | Catalogue counts the active resource descriptions of a participant (deferred, ADR-002) | Catalogue (changed) | OB-R03, OB-R09, BP-OB.03, AD-08, I8, getActiveResourceDescriptionSummary |
| [OFFB-22](OFFB-22.md) | API | Catalogue refuses to publish or approve a resource description of a participant that is not Active | Catalogue (changed) | OB-R06, OB-R10, BP-OB.05, AD-14, I9, getParticipantStatus, addSelfDescription, addResource |
| [OFFB-23](OFFB-23.md) | API | Contract Manager counts the active contracts of its agent (deferred, ADR-002) | Contract Manager (changed) | OB-R02, OB-R08, OB-R09, BP-OB.02, AD-07, AD-09, AD-18, I10, I11, getActiveContractSummary |
| [OFFB-24](OFFB-24.md) | API | Only the governance authority may ask a Contract Manager for its active contracts (deferred, ADR-002) | Contract Manager (changed) | OB-R02, BP-OB.02, AD-07, AD-18, I10, getActiveContractSummary |
| [OFFB-25](OFFB-25.md) | API | Governance Authority requests a forced off-boarding when a check could not be performed | Offboarding service (offboarding-be, new) | OB-R08, OB-R13, OB-R16, BP-OB.08, AD-20, I15, createForcedOffboardingRequest, listForcedOffboardingRequests, cancelForcedOffboardingRequest |
| [OFFB-26](OFFB-26.md) | API | A second operator confirms a forced off-boarding, which then runs with result FORCED | Offboarding service (offboarding-be, new) | OB-R05, OB-R13, OB-R16, BP-OB.09, BP-OB.05, AD-03, AD-20, AD-21, AD-23, I15, confirmForcedOffboardingRequest |
| [OFFB-27](OFFB-27.md) | UI | Governance Authority requests and confirms a forced off-boarding in the participant list | Identity Provider frontend, participant list (changed) | OB-R16, OB-R13, BP-OB.08, BP-OB.09, AD-20, I15, createForcedOffboardingRequest, listForcedOffboardingRequests, confirmForcedOffboardingRequest, cancelForcedOffboardingRequest |
| [OFFB-28](OFFB-28.md) | API | Onboarding records the Tier 1 user ids it creates for a participant | Onboarding (changed) | OB-R05, OB-R06, BP-OB.05, AD-21, I14, getParticipantTier1Users, searchUsers |
| [OFFB-29](OFFB-29.md) | API | Users and Roles lets the Offboarding service disable accounts with a narrow scope | Users and Roles (changed) | OB-R05, OB-R11, BP-OB.05, AD-21, I13, getUserById, updateUserById, searchUsers |
| [OFFB-30](OFFB-30.md) | Enabler | Every participant agent serves the active contract check behind its Tier 2 gateway (deferred, ADR-002) | Contract Manager on every participant agent (enabler, roll-out) | OB-R02, OB-R08, BP-OB.02, AD-07, I10, I11, getActiveContractSummary |
| [OFFB-31](OFFB-31.md) | Enabler | Every connector refuses a participant that is not Active | EDC connector policy extension on every participant agent (enabler, roll-out, 5 Dec 2026) | OB-R06, OB-R17, AD-26, ADR-001, I9, O10, O11 |

## Stories per component

| Component | Stories | Count |
|---|---|---|
| Offboarding service (offboarding-be, new) | OFFB-1, OFFB-2, OFFB-3, OFFB-4, OFFB-5, OFFB-6, OFFB-7, OFFB-8, OFFB-9, OFFB-10, OFFB-11, OFFB-12, OFFB-25, OFFB-26 | 14 |
| Identity Provider (changed) | OFFB-13, OFFB-14, OFFB-15, OFFB-16, OFFB-17 | 5 |
| Identity Provider frontend, participant list (changed) | OFFB-18, OFFB-19, OFFB-20, OFFB-27 | 4 |
| Catalogue (changed) | OFFB-21, OFFB-22 | 2 |
| Contract Manager (changed) | OFFB-23, OFFB-24 | 2 |
| Contract Manager on every participant agent (enabler, round 2) | OFFB-30 | 1 |
| EDC connector on every participant agent (enabler, 5 Dec 2026) | OFFB-31 | 1 |
| Onboarding (changed) | OFFB-28 | 1 |
| Users and Roles (changed) | OFFB-29 | 1 |
| Total | | 31 |

## Coverage: requirements

| Requirement | Stories |
|---|---|
| OB-R01 | OFFB-1, OFFB-3, OFFB-18 |
| OB-R02 | OFFB-5, OFFB-16, OFFB-17, OFFB-23, OFFB-24, OFFB-30 |
| OB-R03 | OFFB-6, OFFB-21 |
| OB-R04 | OFFB-8, OFFB-19 |
| OB-R05 | OFFB-1, OFFB-9, OFFB-10, OFFB-14, OFFB-26, OFFB-28, OFFB-29 |
| OB-R06 | OFFB-1, OFFB-3, OFFB-10, OFFB-13, OFFB-14, OFFB-15, OFFB-20, OFFB-22, OFFB-28, OFFB-31 |
| OB-R07 | OFFB-4, OFFB-9, OFFB-10, OFFB-14, OFFB-15, OFFB-19, OFFB-20, OFFB-31 |
| OB-R08 | OFFB-7, OFFB-8, OFFB-16, OFFB-17, OFFB-19, OFFB-23, OFFB-25, OFFB-30 |
| OB-R09 | OFFB-5, OFFB-6, OFFB-21, OFFB-23 |
| OB-R10 | OFFB-22 |
| OB-R11 | OFFB-2, OFFB-18, OFFB-29 |
| OB-R12 | OFFB-12 |
| OB-R13 | OFFB-2, OFFB-8, OFFB-11, OFFB-25, OFFB-26, OFFB-27 |
| OB-R14 | OFFB-5, OFFB-6 |
| OB-R15 | OFFB-3, OFFB-13, OFFB-14, OFFB-18, OFFB-20 |
| OB-R16 | OFFB-25, OFFB-26, OFFB-27, OFFB-31 |
| OB-R17 | OFFB-31 |

## Coverage: business process steps

| Step | Stories |
|---|---|
| BP-OB.01 | OFFB-1, OFFB-2, OFFB-3, OFFB-4, OFFB-11, OFFB-18 |
| BP-OB.02 | OFFB-5, OFFB-7, OFFB-11, OFFB-16, OFFB-17, OFFB-23, OFFB-24, OFFB-30 |
| BP-OB.03 | OFFB-6, OFFB-7, OFFB-11, OFFB-21 |
| BP-OB.04 | OFFB-7, OFFB-8, OFFB-11, OFFB-19 |
| BP-OB.05 | OFFB-1, OFFB-9, OFFB-10, OFFB-11, OFFB-14, OFFB-15, OFFB-19, OFFB-22, OFFB-26, OFFB-28, OFFB-29 |
| BP-OB.06 | OFFB-12 |
| BP-OB.07 | OFFB-12 |
| BP-OB.08 | OFFB-25, OFFB-27 |
| BP-OB.09 | OFFB-26, OFFB-27 |

BP-OB.07 (the Participant receives the notice) has no system behaviour of its own beyond delivery; OFFB-12 covers it through the Notification Service.

## Coverage: OpenAPI operations of step 2

| operationId | File | Operation | Stories |
|---|---|---|---|
| offboardParticipant | offboarding-v1.yaml | `POST /v1/participants/{participantId}/offboardings` | OFFB-1, OFFB-2, OFFB-3, OFFB-4, OFFB-5, OFFB-6, OFFB-7, OFFB-8, OFFB-9, OFFB-11, OFFB-12, OFFB-18, OFFB-19 |
| getOffboarding | offboarding-v1.yaml | `GET /v1/participants/{participantId}/offboardings/{offboardingId}` | OFFB-11, OFFB-12, OFFB-19 |
| getParticipant | identityprovider-tier1-v2-offboarding-changes.yaml | `GET /tier1/v2/participants/{participantId}` | OFFB-1, OFFB-3, OFFB-5, OFFB-6, OFFB-12, OFFB-13, OFFB-16, OFFB-17, OFFB-20 |
| getParticipantStatus | identityprovider-tier1-v2-offboarding-changes.yaml | `GET /tier1/v2/participants/{participantId}/status` (added in round 2, m23, V6) | OFFB-13, OFFB-22 |
| listParticipants | identityprovider-tier1-v2-offboarding-changes.yaml | `GET /tier1/v2/participants` (filter statuses, added after C15) | OFFB-13, OFFB-20 |
| updateParticipantStatus | identityprovider-tier1-v2-offboarding-changes.yaml | `PUT /tier1/v2/participants/{participantId}/status` | OFFB-1, OFFB-9, OFFB-14 |
| createCredential | identityprovider-tier1-v2-offboarding-changes.yaml | `POST /tier1/v2/participants/{participantId}/credentials` | OFFB-15 |
| updateParticipantCSR | identityprovider-tier1-v2-offboarding-changes.yaml | `PUT /tier1/v2/participants/{participantId}/csr` | OFFB-15, OFFB-16 |
| updateCredential | identityprovider-tier1-v2-offboarding-changes.yaml | `PATCH /tier1/v2/credentials/{credentialId}` | OFFB-15 |
| createParticipantAutomaticRenewal | identityprovider-tier1-v2-offboarding-changes.yaml | `POST /tier1/v2/participants/{participantId}/automaticRenewal` | OFFB-15 |
| updateParticipantAutomaticRenewal | identityprovider-tier1-v2-offboarding-changes.yaml | `PUT /tier1/v2/participants/{participantId}/automaticRenewal` | OFFB-15 |
| getActiveResourceDescriptionSummary | catalogue-active-resource-descriptions-v1.yaml | `GET /v1/participants/{participantId}/activeResourceDescriptionSummary` | OFFB-6, OFFB-21 |
| getActiveContractSummary | contractmanager-active-contracts-v1.yaml | `GET /v1/activeContractSummary` | OFFB-5, OFFB-23, OFFB-24, OFFB-30 |
| storeCSRFromParticipant | identityprovider-tier2-v2-offboarding-changes.yaml (round 2, M4) | `PUT /tier2/v2/csr` | OFFB-15, OFFB-16 |
| requestCredentialsRenewalForParticipant | identityprovider-tier2-v2-offboarding-changes.yaml (round 2, M4) | `POST /tier2/v2/credentials/renew` | OFFB-15 |
| updateCredentialFromParticipant | identityprovider-tier2-v2-offboarding-changes.yaml (round 2, M4) | `PATCH /tier2/v2/credentials` | OFFB-15 |
| addSelfDescription | catalogue-active-resource-descriptions-v1.yaml (round 2, M10; published fc-service path) | `POST /self-descriptions` | OFFB-22 |
| addResource | catalogue-active-resource-descriptions-v1.yaml (round 2, M10; published fc-service path) | `POST /self-descriptions/resource` | OFFB-22 |
| createForcedOffboardingRequest | offboarding-v1.yaml | `POST /v1/participants/{participantId}/forcedOffboardingRequests` (added after the validation) | OFFB-25, OFFB-27 |
| listForcedOffboardingRequests | offboarding-v1.yaml | `GET /v1/participants/{participantId}/forcedOffboardingRequests` | OFFB-25, OFFB-27 |
| confirmForcedOffboardingRequest | offboarding-v1.yaml | `POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation` | OFFB-26, OFFB-27 |
| cancelForcedOffboardingRequest | offboarding-v1.yaml | `POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation` | OFFB-25, OFFB-27 |

Operations of other components, used through interfaces I13 and I14 (changed after the validation, decisions 1 and 2):

| operationId | File | Operation | Stories |
|---|---|---|---|
| searchUsers | published `usersroles-tier1-v2.yaml` (Users and Roles), new scope `user:disable` | `GET /users?email=...` (backfill only; no search by organisation any more) | OFFB-28, OFFB-29 |
| getUserById | published `usersroles-tier1-v2.yaml` (Users and Roles), new scope `user:disable` | `GET /users/{userId}`, read before the write (round 2, M1) | OFFB-10, OFFB-29 |
| updateUserById | published `usersroles-tier1-v2.yaml` (Users and Roles), new scope `user:disable` | `PUT /users/{userId}`: the user as read, with `enabled: false` (M1) | OFFB-10, OFFB-29 |
| getParticipantTier1Users | Onboarding OpenAPI, new operation (shape in step 2 §6) | `GET /v1/participants/{participantId}/tier1Users` | OFFB-10, OFFB-28 |

For reference, the interfaces of ARCHITECTURE.md §5 are covered as well:

| Interface | Stories |
|---|---|
| I1 | OFFB-1, OFFB-2, OFFB-3, OFFB-4, OFFB-8, OFFB-9, OFFB-11, OFFB-18, OFFB-19 |
| I2 | OFFB-11, OFFB-19 |
| I3 | OFFB-1, OFFB-3, OFFB-5, OFFB-6, OFFB-12, OFFB-13, OFFB-16, OFFB-17, OFFB-20 |
| I4 | OFFB-1, OFFB-9, OFFB-14 |
| I5 | OFFB-1, OFFB-9 |
| I6 | OFFB-1, OFFB-9 |
| I7 | OFFB-15, OFFB-16 (Tier 1 and, since round 2, the Tier 2 operations) |
| I8 | OFFB-6, OFFB-7, OFFB-21 |
| I9 | OFFB-13, OFFB-22, OFFB-31 |
| I10 | OFFB-5, OFFB-7, OFFB-23, OFFB-24, OFFB-30 |
| I11 | OFFB-23, OFFB-30 |
| I12 | OFFB-12 |
| I13 | OFFB-10, OFFB-29 |
| I14 | OFFB-10, OFFB-28 |
| I15 | OFFB-25, OFFB-26, OFFB-27 |

## Deliberately not covered

| Item | Why no story |
|---|---|
| EJBCA revocation | Reused unchanged (AD-05): the Identity Provider's existing revoke operation already calls it. Covered through OFFB-1 and OFFB-9, which use that operation. |
| EDC connector and EDC Connector Adapter | Reused (I11); the Contract Manager reads negotiations through the adapter in OFFB-23 (round 2, M14). Whether the adapter needs a new query is open (O4); a story for the adapter follows that answer. |
| Notification Service | Reused unchanged (I12). Deploying it on the governance authority agent (A14) is deployment work, not a story: see S3. |
| Tier 1 and Tier 2 gateways, Keycloak | Reused unchanged; their use is part of OFFB-2 and OFFB-24. |
| Full CDM (A20) | An architecture deliverable with the decided OpenAPI, not team behaviour. |
| Security Attributes Provider: the built-in, non-assignable identity attribute GOVERNANCE_AUTHORITY (validation decision 11) | Assumed (O2, 5 Dec 2026): the ephemeral proof carries it, and the built-in attribute is configuration of the Security Attributes Provider, so it gets no story of its own; to be checked with the IAA owners before go-live. The Contract Manager side is OFFB-24. The mapping of identity attributes to participant roles (decision 10) is Identity Provider behaviour, in OFFB-13. |
| Screens, texts and navigation | Step 5 (UX and UI). The UI stories OFFB-18 to OFFB-20 name the behaviour only. |
| Everything step 1 puts out of scope | Ending contracts, withdrawing resource descriptions, de-provisioning, logs retention, configurable checks, clean-up after off-boarding, a "participant offboarded" event (A23). |

## Coverage result

Every requirement (17: OB-R16 added after the validation, OB-R17 on 5 Dec 2026), every business process step (9, BP-OB.08 and BP-OB.09 added), every OpenAPI operation of step 2 (22: the 7 first listed plus listParticipants, added after C15, the four credential operations added after S6, the four forced request operations added after the validation, and, in round 2, getParticipantStatus, the three Tier 2 operations and the Catalogue's addSelfDescription and addResource), the three Users and Roles operations of I13, the Onboarding operation of I14, and every interface (15) is covered by at least one story. 31 stories (OFFB-31 added 5 Dec 2026).
Every story now rests on an interface or operation of step 2: the gaps found for OFFB-10 (S1) and OFFB-15 and OFFB-16 (S6) were closed in step 2.

ADR-002 (proposed 7 Dec 2026, `02-architecture/adr/`): OFFB-16, OFFB-17, OFFB-21, OFFB-23, OFFB-24 and OFFB-30 are deferred, with their criteria kept and retired. OFFB-22 and OFFB-31 are to become a separate security issue on credential verification, and OFFB-28 and OFFB-29 an identity-model change (Keycloak organisation per participant); they stay as written until the ADR is accepted.
