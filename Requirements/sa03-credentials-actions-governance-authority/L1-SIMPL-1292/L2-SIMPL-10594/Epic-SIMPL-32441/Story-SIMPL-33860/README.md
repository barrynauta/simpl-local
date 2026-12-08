<!--
key: SIMPL-33860
type: Story
summary: "[UI]Participant views details of a ParticipantCredentials"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32441]
created: 2026-09-24
updated: 2026-12-01
-->

# SIMPL-33860 - [UI]Participant views details of a ParticipantCredentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-32441](../README.md) (Epic) › SIMPL-33860 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open User with the onboarder management role (ONBOARDER_M) with access to my own agent configuration

**I want to**

via UI, view the full details of a Participant Credential

**so that**

I can inspect its structure and values, and if possible refresh the Participant Credential

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **WHEN** I open the detail page of a Participant Credential\
    **THEN** the system calls the GET /tier1/v2/participant/participantCredentials/{participantCredentialId} API to retrieve the data\
    **AND** the page displays all attributes in a read-only layout:\
    *ParticipantCredentialIdentifier*\
    *Status* (label displaying the current status: VALID, SUSPENDED, REFRESHABLE, REVOKED)\
    *ParticipantCredential* (rendered as a syntax-highlighted or formatted, uneditable JSON block)\
    *Issuance Date* (formatted date)\
    *Expiration Date* (formatted date)\
    **AND** the page provides action buttons:\
    "Refresh", to refresh the ParticipantCredential (calls the API POST /tier1/v2/participant/participantCredentials/refresh )\
    "Back", to return to the Participant Page where all the ParticipantCredentials are listed (SIMPL-33856)
2. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **WHEN** I open the detail page of a Participant Credential\
    **AND** the system calls the GET /tier1/v2/participant/participantCredentials/{participantCredentialId} API to retrieve the data\
    **AND** the backend returns an error\
    **THEN** the user is redirected back to the Participant Page (SIMPL-33856)\
    **AND** a notification pop-up appears with the response (failure).
3. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I am on the detail page of a Participant Credential\
    **WHEN** I click the "Refresh" button\
    **THEN** the frontend calls the POST /tier1/v2/participant/participantCredentials/refresh API\
    **AND** the detail page refreshes with the updated status\
    **AND** a notification pop-up appears (success or failure).
4. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I am on the detail page of a Participant Credential\
    **WHEN** the status of the ParticipantCredential is "REVOKED"\
    **THEN** the refresh button is disabled
5. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I am on the detail page of a Participant Credential\
    **WHEN** the status of the ParticipantCredential is not "REVOKED"\
    **THEN** the refresh button is enabled
6. **GIVEN** that I am not logged in with the ONBOARDER_M role\
    **WHEN** I attempt to open the detail page of a Participant Credential\
    **THEN** I see the "Role Restricted Access" page\
    **AND** a message stating "Access denied. Your role does not grant permission to view this content."
7. **GIVEN** that I am not logged in\
    **WHEN** I attempt to open the detail page of a Participant Credential\
    **THEN** I am redirected to the agent login page.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32441 - Participant - Installed credentials status (Extension)](../README.md) (Epic)

