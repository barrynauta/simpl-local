# Glossary

From the decided glossary (decision D115). Use these terms in the build, the tests and any text that is not a UI text. The model column names the class of the CDM in `data-model.md`. API names stay as written in the OpenAPI file.

| Term | Definition | Model class | API names |
|---|---|---|---|
| participant | A member organisation of the data space, kept by the Identity Provider; stays in the list after off-boarding. | Participant | `Participant`, `participantId`, `ParticipantRef` |
| participant status | ACTIVE, OFFBOARDING or OFFBOARDED (AD-02). | Participant.status | `ParticipantStatus` |
| off-boarding attempt | One run of the off-boarding for one participant (an offboardParticipant call that reaches the checks, or a confirmed forced request), recorded with its result. | Offboarding | `Offboarding`, `offboardingId`, path `/offboardings` |
| result | COMPLETED, STOPPED, INTERRUPTED or FORCED. | Offboarding.result | `result` |
| check | ACTIVE_CONTRACTS or ACTIVE_RESOURCE_DESCRIPTIONS. | CheckOutcome.check | `CheckOutcome.check` |
| check outcome | PASSED, FAILED, NOT_POSSIBLE or NOT_APPLICABLE; activeCount only with FAILED. | CheckOutcome | `outcome`, `activeCount` |
| forced off-boarding request | A request by one GA operator, with a reason, confirmed by a second one (AD-20). | ForcedOffboardingRequest | `ForcedOffboardingRequest`, `requestId` |
| request state | PENDING, CONFIRMED, CANCELLED or EXPIRED. | ForcedOffboardingRequest.state | `state` |
| agent | A participant agent with its Tier 2 FQDN and the status of its latest credential. | ParticipantAgent | `agents[]`, `tier2Fqdn`, `credentialId`, `credentialStatus` |
| credential | A Tier 2 credential: VALID, SUSPENDED, REVOKED or EXPIRED. | Credential | `Credential`, `credentialId` |
| Tier 1 account | A Tier 1 user id that Onboarding recorded for the participant; off-boarding disables it. | none | `userIds` (Onboarding), `disabledUserIds`, `disabledAccounts`, `failedAccounts` |
| GA operator | A Governance Authority Representative with role IATTR_M. | none | `requestedBy`, `confirmedBy`, `cancelledBy` |
| reason | The operator's mandatory text, 20 to 2000 characters (V1). | Offboarding.reason | `reason` |
| e-mail notice | The EmailNotification published on topic notifications after Offboarded. | none | AsyncAPI `EmailNotification` |
| notification state | NOT_APPLICABLE, QUEUED, SENT or NO_ADDRESS. | Offboarding.notification | `notification` |

## States

| Entity | States | Transitions |
|---|---|---|
| Participant (Identity Provider) | ACTIVE, OFFBOARDING, OFFBOARDED | ARCHITECTURE.md section 3; only the Offboarding service sets them (AD-02) |
| Off-boarding attempt | COMPLETED, STOPPED, INTERRUPTED, FORCED; `recovered` when closed by the recovery job | final once written (append only, AD-12, AD-24) |
| Forced off-boarding request | PENDING to CONFIRMED, CANCELLED or EXPIRED | AD-20, D112 |
| Notification | NOT_APPLICABLE (not COMPLETED or FORCED), NO_ADDRESS, QUEUED to SENT | AD-13 |

Retired synonyms: attempt record and Offboarding (in prose) for off-boarding attempt; lapsed for EXPIRED; four-eyes request for forced off-boarding request; Tier 1 user and account (alone) for Tier 1 account; representative and operator (alone) for GA operator.
