<!--
key: SIMPL-33862
type: Story
summary: "[API] Participant views details of a ParticipantCredential"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32441]
created: 2026-09-24
updated: 2026-12-01
-->

# SIMPL-33862 - [API] Participant views details of a ParticipantCredential

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-32441](../README.md) (Epic) › SIMPL-33862 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open user with the onboarder management role (ONBOARDER_M) with access to my own agent configuration

**I want to**

view, via API, the details of a participant credential of my participant, identified by its unique identifier

**so that**

I can inspect that participant credential issued for my keypair and check its status.

**Acceptance criteria**

1. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I invoke GET /tier1/v2/participant/participantCredentials/{participantCredentialId} (1)\
    **AND** the specified participantCredentialId exists as a valid UUID in the system\
    **THEN** I receive a 200 OK response\
    **AND** the response body contains the details of the participant credential identified by participantCredentialId.
2. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I invoke GET /tier1/v2/participant/participantCredentials/{participantCredentialId}\
    **AND** the specified participantCredentialId does not exist in the system\
    **THEN** I receive a 404 Not Found response.
3. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I invoke GET /tier1/v2/participant/participantCredentials/{participantCredentialId}\
    **AND** the path parameter participantCredentialId is not in a valid UUID format\
    **THEN** I receive a 400 Bad Request response.
4. **GIVEN** I am an authenticated user without the ONBOARDER_M role\
    **WHEN** I invoke GET /tier1/v2/participant/participantCredentials/{participantCredentialId}\
    **THEN** I receive a 403 Forbidden response\
    **AND** no participant credential details are returned.
5. **GIVEN** I am not authenticated\
    **WHEN** I invoke GET /tier1/v2/participant/participantCredentials/{participantCredentialId}\
    **THEN** I receive a 401 Unauthorized response.

(1) Update the Tier 1 Gateway configuration to place this endpoint under the RBAC protected URLs

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32441 - Participant - Installed credentials status (Extension)](../README.md) (Epic)

