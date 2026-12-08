<!--
key: SIMPL-33289
type: Story
summary: "[API] Governance Authority issues verifiable credentials"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-31749]
created: 2026-09-14
updated: 2026-12-01
-->

# SIMPL-33289 - [API] Governance Authority issues verifiable credentials

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1683](../../README.md) (L2) › [SIMPL-31749](../README.md) (Epic) › SIMPL-33289 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Data space agent component

**I want to**

via API, issue a verifiable credential based on a received request payload

**So that**

caller can receive the requested verifiable credentials

**Acceptance Criteria**

1. **GIVEN** the caller is an internal service within the participant agent (and not calling via a Tier 1 gateway)\
    **AND** a valid ParticipantCredential has already been issued for that `participantId`\
    **AND** the bit for the related credential in the BitstringStatusList of purpose refresh is false\
    **WHEN** I send a `POST /tier1/v2/ssi/credentials` request\
    **AND** the body of the ParticipantCredential request (3) is valid and its data matches the data of the existing ParticipantCredential\
    **THEN** I receive a `200 OK` response\
    **AND** the response contains the existing valid ParticipantCredential in `vc+jwt` format.
2. **GIVEN** the caller is an internal service within the participant agent (and not calling via a Tier 1 gateway)\
    **AND** a valid ParticipantCredential has already been issued for that `participantId`\
    **AND** the bit for the related credential in the BitstringStatusList of purpose refresh is false\
    **WHEN** I send a `POST /tier1/v2/ssi/credentials` request\
    **AND** the body of the ParticipantCredential request (3) is valid and its data differs from the data of the existing ParticipantCredential\
    **THEN** I receive a `201 Created` response\
    **AND** a new ParticipantCredential with the updated data is issued\
    **AND** the bitstring status lists are updated accordingly (the old ParticipantCredential revoked)\
    **AND** the response contains the newly issued ParticipantCredential in `vc+jwt` format.
3. **GIVEN** the caller is an internal service within the participant agent (and not calling via a Tier 1 gateway)\
    **AND** the existing ParticipantCredential associated with the participant has expired or is nearing expiration (the related refresh bit is set to true)\
    **WHEN** I send a `POST /tier1/v2/ssi/credentials` request\
    **AND** the body of the ParticipantCredential request (3) is valid\
    **THEN** I receive a `201 Created` response\
    **AND** a refreshed ParticipantCredential is issued\
    **AND** the bitstring status lists are updated accordingly (the old ParticipantCredential revoked)\
    **AND** the response contains the newly refreshed ParticipantCredential in `vc+jwt` format.
4. **GIVEN** the caller is an internal service within the participant agent (and not calling via a Tier 1 gateway)\
    **AND** the existing ParticipantCredential associated with the participant has been revoked\
    **WHEN** I send a `POST /tier1/v2/ssi/credentials` request\
    **AND** the body of the ParticipantCredential request (3) is valid\
    **THEN** I receive a `201 Created` response\
    **AND** a new ParticipantCredential is issued\
    **AND** the response contains the newly issued ParticipantCredential in `vc+jwt` format.
5. **GIVEN** the caller is an internal service within the participant agent (and not calling via a Tier 1 gateway)\
    **AND** no ParticipantCredential has been issued yet for this participant\
    **WHEN** I send a `POST /tier1/v2/ssi/credentials` request\
    **AND** the body of the ParticipantCredential request (3) is valid\
    **THEN** I receive a `201 Created` response\
    **AND** the ParticipantCredential is issued for the first time\
    **AND** the response contains the newly issued ParticipantCredential in `vc+jwt` format.
6. **GIVEN** the caller is an internal service within the participant agent (and not calling via a Tier 1 gateway)\
    **WHEN** I send a `POST /tier1/v2/ssi/credentials` request\
    **AND** the request is malformed\
    **THEN** I receive a `400 Bad Request` response.

**(1) Improvements will extend the issued credential types**

(2) Update the Tier 1 Gateway configuration to place this endpoint under the denied URLs

(3) ParticipantCredential request: \_"\_*Credential type"* equals "ParticipantCredential", and the necessary data is provided to issue the \[REDACTED\]: the unique identifier of the participant

"tierTwoGatewayUrl": the URL of the Tier 2 Gateway of the participant agent

"publicGatewayUrl": the URL of the public gateway of the participant agent

"isGovernanceAuthority": indicates whether the participant is a governance authority

"activeCredentialUrl": the URL of the active credential of the participant

"tierOnePublicKey": Public key of the Tier 1 JWT signing

"holder": Information identifying the holder of the ParticipantCredential

"identityAttributes": List of identity attributes associated with the participant

(4) BitstringStatusList management - For each status purpose:

1. Check the database to find which bitstring status list is currently in use.
    1. If none exists yet, create one, with all bits set to 0.
2. For that bitstring status list, determine the `statusListIndex` to use for the credential being issued:
    1. A counter of the credentials issued can be kept and incremented each time.
    2. If the maximum number (to be defined) for that bitstring status list has been reached, create a new bitstring status list, make it the one in use, and reset the counter.
    3. Once a `statusListIndex` has been used in a bitstring status list, it cannot be reused.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31749 - Governance Authority issues credentials to approved data space participant (Extension)](../README.md) (Epic)

