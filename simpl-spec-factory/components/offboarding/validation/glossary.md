# Glossary draft: Offboarding (step 23b)

Draft from the specs of commit e9fc2ce7. The step 1 to 5 specs were written in one run with one vocabulary and checked by the validation (m5: the names are those of the OpenAPI files), so most terms are `agreed`. Step 30 settles the `proposed` rows. No CDM exists yet (D-001); the CDM column names the class of the conceptual model, ARCHITECTURE.md section 7 (`CM:<Class>`).

Status: `agreed` = all sources already use one term; `proposed` = a choice among synonyms; `open` = the sources disagree on the meaning.

## Terms

| Term | Definition (from the specs) | CDM class id | API schema and field | Stories and ACs | Synonyms found (where) | Status |
|---|---|---|---|---|---|---|
| participant | A member organisation of the data space, kept by the Identity Provider; it stays in the list after off-boarding (OB-R15). | CM:Participant | IdP `Participant`, `participantId`; offboarding-v1 `ParticipantRef` | all | data space participant (BP-OB) | agreed |
| participant status | The life-cycle status of a participant: ACTIVE, OFFBOARDING or OFFBOARDED (AD-02). | CM:Participant.status | IdP `ParticipantStatus`; `participant.status` | OFFB-1, OFFB-3, OFFB-13, OFFB-14, OFFB-20 | Active, Offboarding, Offboarded (prose, UI) | agreed |
| off-boarding attempt | One call of offboardParticipant (or a confirmed forced request) that runs the checks; recorded with its result (AD-12). | CM:Offboarding | `Offboarding`, `offboardingId`, path `/offboardings` | OFFB-1, OFFB-8, OFFB-9, OFFB-11, OFFB-19 | attempt (prose), Offboarding (schema), attempt record (section 6) | proposed |
| result | The end of an attempt: COMPLETED, STOPPED, INTERRUPTED or FORCED. | CM:Offboarding.result | `Offboarding.result` | OFFB-1, OFFB-8, OFFB-9, OFFB-26 | Completed, Stopped, Interrupted, Forced (prose, UI) | agreed |
| check | One verification before any change: ACTIVE_CONTRACTS or ACTIVE_RESOURCE_DESCRIPTIONS. | CM:CheckOutcome.check | `CheckOutcome.check` | OFFB-5, OFFB-6, OFFB-7, OFFB-8 | verification (BP-OB.02, BP-OB.03) | agreed |
| check outcome | PASSED, FAILED, NOT_POSSIBLE or NOT_APPLICABLE, with activeCount for FAILED. | CM:CheckOutcome | `CheckOutcome.outcome`, `activeCount` | OFFB-5 to OFFB-8 | could not be performed (BP), Not possible (UI) | agreed |
| forced off-boarding request | A request by one operator, with a reason, to off-board a participant whose last attempt stopped only on NOT_POSSIBLE; confirmed by a second operator (AD-20). | CM:ForcedOffboardingRequest | `ForcedOffboardingRequest`, `requestId` | OFFB-25, OFFB-26, OFFB-27 | forced request (prose), four-eyes request | agreed |
| request state | PENDING, CONFIRMED, CANCELLED or EXPIRED. | CM:ForcedOffboardingRequest.state | `ForcedOffboardingRequest.state` | OFFB-25, OFFB-26 | lapses (BP-OB.09) for EXPIRED | agreed |
| agent | A participant agent recorded by the Identity Provider with its Tier 2 FQDN and the status of its latest credential (AD-19). | CM:ParticipantAgent | IdP `ParticipantAgent`, `agents[]`, `tier2Fqdn`, `credentialStatus` | OFFB-5, OFFB-7, OFFB-16, OFFB-17 | participant agent, agent address | agreed |
| credential | A Tier 2 credential of the participant: VALID, SUSPENDED, REVOKED or EXPIRED, identified by credentialId. | CM:Credential | IdP `Credential`, `credentialId` | OFFB-1, OFFB-9, OFFB-15 | certificate (when the X.509 side is meant) | agreed |
| Tier 1 account | A Tier 1 user that Onboarding recorded for the participant and that off-boarding disables (AD-21). | none | Onboarding `userIds`; Offboarding `disabledUserIds`, `disabledAccounts`, `failedAccounts` | OFFB-1, OFFB-10, OFFB-28, OFFB-29 | Tier 1 user id, account, user | proposed |
| GA operator | A Governance Authority Representative with role IATTR_M, who may off-board and request or confirm a forced off-boarding. | none | token `realm_access.roles` IATTR_M; `requestedBy`, `confirmedBy` | OFFB-1, OFFB-2, OFFB-18, OFFB-25, OFFB-26 | Governance Authority Representative (stories), operator, representative (BP) | proposed |
| reason | The operator's mandatory text, 20 to 2000 characters, on every off-boarding and every forced request (V1). | CM:Offboarding.reason | `reason` | OFFB-1, OFFB-3, OFFB-25 | | agreed |
| e-mail notice | The EmailNotification the Offboarding service publishes on Kafka topic notifications after Offboarded (AD-13). | none | AsyncAPI `EmailNotification`; `Offboarding.notification` | OFFB-12 | notice (BP-OB.06), e-mail | agreed |
| notification state | NOT_APPLICABLE, QUEUED, SENT or NO_ADDRESS. | CM:Offboarding.notification | `Offboarding.notification` | OFFB-1, OFFB-12, OFFB-19 | | agreed |

## Value sets

| Entity | State | Model (section 7) | API enum | Criteria | UI (texts.json) |
|---|---|---|---|---|---|
| Participant | ACTIVE / OFFBOARDING / OFFBOARDED | status | IdP `ParticipantStatus` | OFFB-13, OFFB-14 | `participants.status.*` |
| Off-boarding attempt | COMPLETED / STOPPED / INTERRUPTED / FORCED | result | `Offboarding.result` | OFFB-1, OFFB-8, OFFB-9, OFFB-26 | `offb.result.*` (headings per result) |
| Check outcome | PASSED / FAILED / NOT_POSSIBLE / NOT_APPLICABLE | outcome | `CheckOutcome.outcome` | OFFB-5 to OFFB-8 | `offb.result.outcome.*` |
| Forced request | PENDING / CONFIRMED / CANCELLED / EXPIRED | state | `ForcedOffboardingRequest.state` | OFFB-25 to OFFB-27 | `offb.forced.*`, `participants.status.forcedPending` |
| Notification | NOT_APPLICABLE / QUEUED / SENT / NO_ADDRESS | notification | `Offboarding.notification` | OFFB-12, OFFB-19 | `offb.result.notification.*` |
| Credential | VALID / SUSPENDED / REVOKED / EXPIRED | status | IdP `CredentialStatus` (published) | OFFB-1, OFFB-9 | existing texts of the Identity Provider frontend (U1) |
