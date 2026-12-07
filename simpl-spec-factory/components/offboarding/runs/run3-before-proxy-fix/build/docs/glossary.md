# Glossary

From the decided glossary (D115). UI wording comes from `texts.json` by key. API names stay as in the OpenAPI file. The model class is the class of the conceptual model, ARCHITECTURE.md section 7 (D114).

## Terms

| Term | Definition | Model class | In the code and API |
|---|---|---|---|
| participant | A member organisation of the data space, kept by the Identity Provider. It stays in the list after off-boarding. | Participant | `participantId` |
| participant status | ACTIVE, OFFBOARDING or OFFBOARDED (AD-02). | Participant.status | `participantStatus` |
| off-boarding attempt | One run of the off-boarding for one participant, recorded with its result. | Offboarding | `Offboarding`, `offboardingId`, tables `attempt_start` and `attempt_end` |
| result | COMPLETED, STOPPED, INTERRUPTED or FORCED. | Offboarding.result | `result` |
| check | ACTIVE_CONTRACTS or ACTIVE_RESOURCE_DESCRIPTIONS. | CheckOutcome.check | `checks[].check` |
| check outcome | PASSED, FAILED, NOT_POSSIBLE or NOT_APPLICABLE. activeCount only with FAILED. | CheckOutcome | `outcome`, `activeCount` |
| forced off-boarding request | A request by one GA operator, with a reason, confirmed by a second one (AD-20). | ForcedOffboardingRequest | table `forced_request`, `requestId` |
| request state | PENDING, CONFIRMED, CANCELLED or EXPIRED. | ForcedOffboardingRequest.state | `state` |
| agent | A participant agent with its Tier 2 FQDN and the status of its latest credential. | ParticipantAgent | `tier2Fqdn`, `credentialId`, `credentialStatus` |
| credential | A Tier 2 credential: VALID, SUSPENDED, REVOKED or EXPIRED. | Credential | `credentialId` |
| credentialId | `z` plus base58btc of the SHA-256 multihash of the DER SubjectPublicKeyInfo, at most 48 characters (D119). | Credential | `CredentialIdFunction` |
| Tier 1 account | A Tier 1 user id that Onboarding recorded for the participant. Off-boarding disables it. | none | `disabledUserIds`, `disabledAccounts`, `failedAccounts` |
| GA operator | A Governance Authority Representative with role IATTR_M. | none | `requestedBy`, `confirmedBy`, `cancelledBy` |
| reason | The operator's mandatory text, 20 to 2000 characters (V1). | Offboarding.reason | `reason` |
| e-mail notice | The EmailNotification published on topic `notifications` after Offboarded. | none | AsyncAPI `EmailNotification`, table `email_outbox` |
| notification state | NOT_APPLICABLE, QUEUED, SENT or NO_ADDRESS. | Offboarding.notification | `notification` |
| participant lock | A row that lets only one attempt run per participant. It expires after 120 s. | none | table `participant_lock` |
| outbox | Rows written with the attempt end and sent later to Kafka by the relay job. | none | table `email_outbox` |
| recovery job | Closes an attempt left without an end entry after a crash (AD-24). | none | `Jobs` |
| test clock | A settable clock on the management port for the forced-request expiry (E117). | none | `/test/clock` |

## States

| Entity | States | Transitions |
|---|---|---|
| Participant (Identity Provider stub) | ACTIVE, OFFBOARDING, OFFBOARDED | Only the Offboarding service sets them (AD-02). |
| Off-boarding attempt | COMPLETED, STOPPED, INTERRUPTED, FORCED; `recovered` when closed by the recovery job | Final once written (append only, AD-12, AD-24). |
| Forced off-boarding request | PENDING to CONFIRMED, CANCELLED or EXPIRED | AD-20, D112. |
| Outbox row (internal) | HELD, QUEUED, SENT, DROPPED, NO_ADDRESS | QUEUED to SENT by the relay. |
