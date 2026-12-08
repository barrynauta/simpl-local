<!--
key: SIMPL-33858
type: Story
summary: "[API] Participant refresh a ParticipantCredential"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32441]
created: 2026-09-24
updated: 2026-12-01
-->

# SIMPL-33858 - [API] Participant refresh a ParticipantCredential

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-32441](../README.md) (Epic) › SIMPL-33858 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open user with the onboarder management role (ONBOARDER_M) with access to my own agent configuration

**I want to**

refresh, via API, the participant credential of my participant

**so that**

my participant holds a valid participant credential that it can use for Tier 2 communication with other dataspace participants.

**Acceptance criteria**

1. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** my participant has an active participant credential that is valid and does not need a refresh\
    **WHEN** I invoke POST /tier1/v2/participant/participantCredentials/refresh\
    **THEN** the component calls POST /tier2/v2/participant/participantCredential/refresh on the Dataspace Governance Authority\
    **AND** I receive a 200 OK response\
    **AND** the response body contains the existing valid participant credential.
2. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** my participant has an active participant credential that is expired or nearing expiration (related refresh bit is true)\
    **WHEN** I invoke POST /tier1/v2/participant/participantCredentials/refresh\
    **THEN** the component calls POST /tier2/v2/participant/participantCredential/refresh on the Dataspace Governance Authority\
    **AND** I receive a 200 OK response\
    **AND** a refreshed participant credential is issued\
    **AND** the response body contains the newly refreshed participant credential.
3. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** the public gateway URL is not yet set\
    **WHEN** I invoke POST /tier1/v2/participant/participantCredentials/refresh\
    **THEN** I receive a 400 Bad Request response\
    **AND** no participant credential is refreshed.
4. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** my participant has an active participant credential that needs a refresh\
    **WHEN** I invoke POST /tier1/v2/participant/participantCredentials/refresh\
    **AND** the Tier 2 API of the Dataspace Governance Authority returns an invalid response (anything other than the expected 200 OK or 400 if public gateway URL is not yet set)\
    **THEN** I receive a 502 Bad Gateway response.
5. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** my participant has an active participant credential that needs a refresh\
    **WHEN** I invoke POST /tier1/v2/participant/participantCredentials/refresh\
    **AND** the Tier 2 API of the Dataspace Governance Authority does not respond\
    **THEN** I receive a 504 Gateway Timeout response.
6. **GIVEN** I am an authenticated user without the ONBOARDER_M role\
    **WHEN** I invoke POST /tier1/v2/participant/participantCredentials/refresh\
    **THEN** I receive a 403 Forbidden response\
    **AND** no participant credential is refreshed.
7. **GIVEN** I am not authenticated\
    **WHEN** I invoke POST /tier1/v2/participant/participantCredentials/refresh\
    **THEN** I receive a 401 Unauthorized response.

(1) Update the Tier 1 Gateway configuration to place this endpoint under the RBAC protected URLs,

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32441 - Participant - Installed credentials status (Extension)](../README.md) (Epic)

