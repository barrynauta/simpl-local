<!--
key: SIMPL-33857
type: Story
summary: "[UI] Governance Authority views the details of a ParticipantCredentials for a Participant"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32437]
created: 2026-09-24
updated: 2026-12-01
-->

# SIMPL-33857 - [UI] Governance Authority views the details of a ParticipantCredentials for a Participant

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-32437](../README.md) (Epic) › SIMPL-33857 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open User with the identity attribute management role (IATTR_M)

**I want to**

via UI, view the full details of a Participant Credential, with options to change its status

**so that**

I can inspect its structure and values, and perform lifecycle actions like activation, suspension, or revocation

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the IATTR_Mrole\
    **WHEN** I open the detail page of a Participant Credential\
    **THEN** the system calls the GET /tier1/v2/ssi/participantCredentials/{credentialId} API to retrieve the data\
    **AND** the page displays all attributes in a read-only layout:\
    *ParticipantCredentialIdentifier*\
    *Status* (label displaying the current status: ACTIVE, VALID, EXPIRED, SUSPENDED, REFRESHABLE, REVOKED)\
    *ParticipantCredential* (rendered as a syntax-highlighted or formatted, uneditable JSON block)\
    *Issuance Date* (formatted date)\
    *Expiration Date* (formatted date)\
    **AND** the page provides action buttons:\
    "Suspend/activate", to suspend/activate the ParticipantCredential (the button opens the usual confirmation modal - calls the PATCH /tier1/v2/ssi/credentials/{credentialId} API )\
    "Revoke", to revoke the ParticipantCredential (the button opens the usual confirmation modal - calls the PATCH /tier1/v2/ssi/credentials/{credentialId} API )\
    "Back", to return to the Participant Page where all the ParticipantCredentials are listed (SIMPL-33856)
2. **GIVEN** that I am logged in with the IATTR_M role\
    **WHEN** I open the detail page of a Participant Credential\
    **AND** the system calls the GET /tier1/v2/ssi/participantCredentials/{credentialId} API to retrieve the data\
    **AND** the backend returns an error\
    **THEN** the user is redirected back to the Participant Page (SIMPL-33856)\
    **AND** a notification pop-up appears with the response (failure).
3. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I am on the detail page of a Participant Credential\
    **WHEN** I click the "Suspend/Activate" button\
    **THEN** a modal pop-up appears asking me to confirm the action (e.g., "Are you sure you want to suspend/activate the ParticipantCredential?")
4. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I have opened the "Suspend/Activate" modal\
    **WHEN** I click the confirm button inside the modal\
    **THEN** the frontend calls the PATCH /tier1/v2/ssi/credentials/{credentialId} API\
    **AND** the modal closes, the detail page refreshes with the updated status\
    **AND** a notification pop-up appears (success or failure).
5. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I am on the detail page of a Participant Credential\
    **WHEN** the status of the ParticipantCredential is already "REVOKED"\
    **THEN** the suspend/activate and revoke buttons are disabled
6. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I am on the detail page of a Participant Credential\
    **WHEN** the status of the ParticipantCredential is not already "REVOKED"\
    **THEN** the suspend/activate and revoke buttons are enabled
7. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I am on the detail page of a Participant Credential\
    **AND** the revoke button is enabled\
    **WHEN** I click the "Revoke" button\
    **THEN** a confirmation modal pop-up appears stating Are you sure you want to revoke the ParticipantCredential?"
8. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I have opened the "Revoke" confirmation modal\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the PATCH /tier1/v2/ssi/credentials/{credentialId} API\
    **AND** the backend returns successfully\
    **THEN** the user is redirected back to the Participant Page where all the ParticipantCredentials are listed (SIMPL-33856)\
    **AND** a notification pop-up appears with the response (success).
9. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I have opened the "Revoke" confirmation modal\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the PATCH /tier1/v2/ssi/credentials/{credentialId} API\
    **AND** the backend returns an error\
    **THEN** a notification pop-up appears with the response (failure).
10. **GIVEN** that I am not logged in with the IATTR_M role\
    **WHEN** I attempt to open the detail page of a Participant Credential\
    **THEN** I see the "Role Restricted Access" page\
    **AND** a message stating "Access denied. Your role does not grant permission to view this content."
11. **GIVEN** that I am not logged in\
    **WHEN** I attempt to open the detail page of a Participant Credential\
    **THEN** I am redirected to the agent login page.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32437 - Dataspace Governance Authority - Credentials information on participants (Extension)](../README.md) (Epic)

