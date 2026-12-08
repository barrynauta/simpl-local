<!--
key: SIMPL-33864
type: Story
summary: "[API] Governance Authority views the details of a ParticipantCredentials for a Participant"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32437]
created: 2026-09-24
updated: 2026-12-01
-->

# SIMPL-33864 - [API] Governance Authority views the details of a ParticipantCredentials for a Participant

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-32437](../README.md) (Epic) › SIMPL-33864 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of the Dataspace Governance Authority with the Tier 2 identity attributes manager role (IATTR_M)

**I want to**

view, via API, the details of a participant credential identified by its unique identifier

**so that**

I can inspect that specific participant credential held by the participant.

**Acceptance criteria**

1. **GIVEN** I am an authenticated user with the IATTR_M role\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials/{credentialId} (1)\
    **AND** the specified credentialId exists as a valid UUID in the system\
    **THEN** I receive a 200 OK response\
    **AND** the response body contains the details of the participant credential identified by credentialId.
2. **GIVEN** I am an authenticated user with the IATTR_M role\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials/{credentialId}\
    **AND** the specified credentialId does not exist in the system\
    **THEN** I receive a 404 Not Found response.
3. **GIVEN** I am an authenticated user with the IATTR_M role\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials/{credentialId}\
    **AND** the path parameter credentialId is not in a valid UUID format\
    **THEN** I receive a 400 Bad Request response.
4. **GIVEN** I am an authenticated user without the IATTR_M role\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials/{credentialId}\
    **THEN** I receive a 403 Forbidden response\
    **AND** no participant credential details are returned.
5. **GIVEN** I am not authenticated\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials/{credentialId}\
    **THEN** I receive a 401 Unauthorized response.

(1) Update the Tier 1 Gateway configuration to place this endpoint under the RBAC protected URLs

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32437 - Dataspace Governance Authority - Credentials information on participants (Extension)](../README.md) (Epic)

