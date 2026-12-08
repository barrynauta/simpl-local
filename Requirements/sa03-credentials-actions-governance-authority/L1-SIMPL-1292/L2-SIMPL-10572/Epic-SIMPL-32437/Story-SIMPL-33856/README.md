<!--
key: SIMPL-33856
type: Story
summary: "[UI][IMPROVEMENT] Governance Authority lists ParticipantCredentials for each Participant"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32437]
created: 2026-09-24
updated: 2026-12-01
-->

# SIMPL-33856 - [UI][IMPROVEMENT] Governance Authority lists ParticipantCredentials for each Participant

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-32437](../README.md) (Epic) › SIMPL-33856 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open User with the identity attribute management role (IATTR_M)

**I want to**

via UI, view and filter the list of Participant Credentials a participant possesses

**so that**

I have a clear overview of the issued Participant Credential and I can properly manage them

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the IATTR_M role\
    **WHEN** I open the page /identity-provider/participants/{participantId}\
    **THEN** I see a new tab "ParticipantCredentials" along with "Credentials", "Identity Attributes", etc
2. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **WHEN** I click the tab "ParticipantCredentials"\
    **THEN** the page displays a paginated table with the following column headers: "ParticipantCredentialId", "Status", "Issuance Date", "Expiration Date", "Actions".\
    **AND** the table contains a paginated list of Participant Credentials fetched via the GET /tier1/v2/ssi/participantCredentials?participantId={participantId} API, supporting page and pageSize parameters\
    **AND** the "Actions" column contains:\
    an icon to navigate to the participant credential detail page (redirects to  GET /tier1/v2/ssi/participantCredentials/{credentialId} )\
    an icon to suspend/activate participant credential (the button opens a confirmation modal - calls the API:  PATCH /tier1/v2/ssi/credentials/{credentialId} )\
    an icon to revoke participant credential (the button opens a confirmation modal - calls the API:  PATCH /tier1/v2/ssi/credentials/{credentialId} )
3. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** I specify search filters using the usual filter component:\
    **AND** I specify search filters (using the usual filter component):\
    *Status* (single-select dropdown supporting "Active", "Valid", "Expired", "Suspended, "Revoked", "Refreshable" mapped to the status query param)\
    *Issuance Date* (date/date-range filter mapped to the issuanceDateTo/issuanceDateFrom query param)\
    *Expiration Date* (date/date-range filter mapped to the expirationDateTo/expirationDateFrom query param)\
    **THEN** the system calls GET /tier1/v2/ssi/participantCredentials?participantId={participantId} passing the chosen query parameters\
    **AND** updates the table to display only the matching Participant Credentials.
4. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** I filter the Participant Credentials list\
    **AND** the API GET /tier1/v2/ssi/participantCredentials?participantId={participantId}  returns an empty array for items\
    **THEN** a message is shown inside the table body: "No data to display".
5. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** I filter the Participant Credentials list\
    **AND** the API GET /tier1/v2/ssi/participantCredentials?participantId={participantId} returns an error\
    **THEN** a notification pop-up appears (failure).
6. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** I select a column header to sort the table\
    **THEN** the system updates the sort query parameter in the GET /tier1/v2/ssi/participantCredentials?participantId={participantId} call according to the selected property:\
      Issuance Date -> issuanceDate / -issuanceDate\
      Expiration Date -> expirationDate / -expirationDate\
    **AND** the table items refresh reflecting the requested order.
7. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** I click the "Suspend/activate" icon button\
    **THEN** a confirmation modal pop-up appears stating "Are you sure you want to suspend/activate the ParticipantCredential?"
8. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **AND** I've clicked the "Suspend/activate" icon button\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the PATCH /tier1/v2/ssi/credentials/{credentialId} API\
    **AND** the backend returns successfully\
    **THEN** the modal closes\
    **AND** the list section refreshes with the updated status\
    **AND** a success notification pop-up appears.
9. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **AND** I've clicked the "Suspend/activate" icon button\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the PATCH /tier1/v2/ssi/credentials/{credentialId} API\
    **AND** the backend returns an error\
    **THEN** the modal closes\
    **AND** a notification pop-up appears (failure).
10. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **AND** the Revoke button of the selected ParticipantCredential is enabled\
    **WHEN** I click the "Revoke" icon button\
    **THEN** a confirmation modal pop-up appears stating "Are you sure you want to revoke the ParticipantCredential?"
11. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **AND** I have opened the "Revoke" confirmation modal\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the PATCH /tier1/v2/ssi/credentials/{credentialId} API\
    **AND** the backend returns successfully\
    **THEN** the modal closes\
    **AND** the list section refreshes\
    **AND** a notification pop-up appears with the response (success).
12. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **AND** I have opened the "Revoke" confirmation modal\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the PATCH /tier1/v2/ssi/credentials/{credentialId} API\
    **AND** the backend returns an error\
    **THEN** the modal closes\
    **AND** the list section refreshes\
    **AND** a notification pop-up appears with the response (failure).
13. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** the status of a ParticipantCredential is "Revoked"\
    **THEN** the related revoke button is disabled\
    **AND** the suspend/activate button is disabled
14. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I've opened the page /identity-provider/participants/{participantId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** the status of a ParticipantCredential is not "Revoked" \
    **THEN** the related revoke button is enabled\
    **AND** the suspend/activate button is enabled

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32437 - Dataspace Governance Authority - Credentials information on participants (Extension)](../README.md) (Epic)

