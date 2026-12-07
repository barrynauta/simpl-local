# Glossary: Offboarding (step 30, final for this build)

Decided from the draft in `../validation/glossary.md` (decision D115). Use these terms in the build, the tests and any text that is not a UI text; UI wording comes from `specs/ux/texts.json` by key. API names stay as written in the OpenAPI files (D101). The model column names the class of the conceptual model, ARCHITECTURE.md section 7 (D114).

## Terms

| Term | Definition | Model class | API names | Retired synonyms | Decision |
|---|---|---|---|---|---|
| participant | A member organisation of the data space, kept by the Identity Provider; stays in the list after off-boarding. | Participant | `Participant`, `participantId`, `ParticipantRef` | data space participant (only in the process text) | D115 |
| participant status | ACTIVE, OFFBOARDING or OFFBOARDED (AD-02). | Participant.status | `ParticipantStatus` | | D115 |
| off-boarding attempt | One run of the off-boarding for one participant (an offboardParticipant call that reaches the checks, or a confirmed forced request), recorded with its result. | Offboarding | `Offboarding`, `offboardingId`, path `/offboardings` | attempt record, Offboarding (in prose) | D115 |
| result | COMPLETED, STOPPED, INTERRUPTED or FORCED. | Offboarding.result | `result` | | D115 |
| check | ACTIVE_CONTRACTS or ACTIVE_RESOURCE_DESCRIPTIONS. | CheckOutcome.check | `CheckOutcome.check` | verification (only in the process text) | D115 |
| check outcome | PASSED, FAILED, NOT_POSSIBLE or NOT_APPLICABLE; activeCount only with FAILED. | CheckOutcome | `outcome`, `activeCount` | | D115 |
| forced off-boarding request | A request by one GA operator, with a reason, confirmed by a second one (AD-20). | ForcedOffboardingRequest | `ForcedOffboardingRequest`, `requestId` | four-eyes request | D115 |
| request state | PENDING, CONFIRMED, CANCELLED or EXPIRED. | ForcedOffboardingRequest.state | `state` | lapsed (use EXPIRED) | D112, D115 |
| agent | A participant agent with its Tier 2 FQDN and the status of its latest credential. | ParticipantAgent | `agents[]`, `tier2Fqdn`, `credentialId`, `credentialStatus` | agent address | D115 |
| credential | A Tier 2 credential: VALID, SUSPENDED, REVOKED or EXPIRED. | Credential | `Credential`, `credentialId` | | D104 |
| Tier 1 account | A Tier 1 user id that Onboarding recorded for the participant; off-boarding disables it. | none | `userIds` (Onboarding), `disabledUserIds`, `disabledAccounts`, `failedAccounts` | Tier 1 user, account, user (alone) | D105, D115 |
| GA operator | A Governance Authority Representative with role IATTR_M. | none | `requestedBy`, `confirmedBy`, `cancelledBy` | representative, operator (alone) | E101, D115 |
| reason | The operator's mandatory text, 20 to 2000 characters (V1). | Offboarding.reason | `reason` | | D115 |
| e-mail notice | The EmailNotification published on topic notifications after Offboarded. | none | AsyncAPI `EmailNotification` | notice, e-mail (alone) | E105 |
| notification state | NOT_APPLICABLE, QUEUED, SENT or NO_ADDRESS. | Offboarding.notification | `notification` | | D115 |

## States

| Entity | States | Transitions |
|---|---|---|
| Participant (Identity Provider stub) | ACTIVE, OFFBOARDING, OFFBOARDED | ARCHITECTURE.md section 3; only the Offboarding service sets them (AD-02) |
| Off-boarding attempt | COMPLETED, STOPPED, INTERRUPTED, FORCED; `recovered` when closed by the recovery job | final once written (append only, AD-12, AD-24) |
| Forced off-boarding request | PENDING to CONFIRMED, CANCELLED or EXPIRED | AD-20, D112 |
| Notification | NOT_APPLICABLE (not COMPLETED or FORCED), NO_ADDRESS, QUEUED to SENT | AD-13 |
