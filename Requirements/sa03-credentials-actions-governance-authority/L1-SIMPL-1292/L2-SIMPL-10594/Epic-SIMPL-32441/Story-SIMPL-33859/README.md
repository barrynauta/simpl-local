<!--
key: SIMPL-33859
type: Story
summary: "[UI][IMPROVEMENT] Participant lists ParticipantCredentials"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32441]
created: 2026-09-24
updated: 2026-12-01
-->

# SIMPL-33859 - [UI][IMPROVEMENT] Participant lists ParticipantCredentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-32441](../README.md) (Epic) › SIMPL-33859 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open User with the onboarder management role (ONBOARDER_M) access to my own agent configuration

**I want to**

via UI, view and filter the list of my Participant Credentials

**so that**

I have a clear overview of the Participant Credentials issued for my keypair and can check their status

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **WHEN** I open the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **THEN** I see a new tab "ParticipantCredentials" along with the other existing tabs on the keypair page\
    **AND** the page shows the Participant Credentials belonging to my participant and the associated keypair
2. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I've opened the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **WHEN** I click the tab "ParticipantCredentials"\
    **THEN** the page displays a paginated table with the following column headers: "ParticipantCredentialId", "Status", "Issuance Date", "Expiration Date", "Actions".\
    **AND** the table contains a paginated list of Participant Credentials fetched via the GET /tier1/v2/participant/participantCredentials API, supporting page and pageSize parameters\
    **AND** the "Actions" column contains:\
    an icon to navigate to the participant credential detail page (redirects to SIMPL-33860 )\
    an icon to check and eventually refresh the participant credential (calls the API: POST /tier1/v2/participant/participantCredentials/refresh )
3. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I've opened the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** I click the "View Details" icon button\
    **THEN** the system navigates me to the Participant Credential detail page SIMPL-33860 for the selected credential.
4. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I've opened the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** I specify search filters using the usual filter component:\
    Status (single-select dropdown supporting "Valid", "Suspended", "Revoked", "Refreshable" mapped to the status query param)\
    Issuance Date (date/date-range filter mapped to the issuanceDate query param)\
    Expiration Date (date/date-range filter mapped to the expirationDate query param)\
    **THEN** the system calls GET /tier1/v2/participant/participantCredentials passing the chosen query parameters\
    **AND** updates the table to display only the matching Participant Credentials.
5. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I've opened the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** I filter the Participant Credentials list\
    **AND** the API GET /tier1/v2/participant/participantCredentials returns an empty array for items\
    **THEN** a message is shown inside the table body: "No data to display".
6. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I've opened the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** I filter the Participant Credentials list\
    **AND** the API GET /tier1/v2/participant/participantCredentials returns an error\
    **THEN** a notification pop-up appears (failure).
7. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I've opened the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** I select a column header to sort the table\
    **THEN** the system updates the sort query parameter in the GET /tier1/v2/participant/participantCredentials call according to the selected property:\
    Issuance Date -> issuanceDate / -issuanceDate\
    Expiration Date -> expirationDate / -expirationDate\
    **AND** the table items refresh reflecting the requested order.
8. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I've opened the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** I click the "Refresh" icon button\
    **THEN** no confirmation modal appears\
    **AND** the frontend calls the API POST /tier1/v2/participant/participantCredentials/refresh for the selected Participant Credential.
9. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I've opened the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **AND** I've clicked the "Refresh" icon button\
    **WHEN** the frontend calls the API POST /tier1/v2/participant/participantCredentials/refresh\
    **AND** the backend returns successfully\
    **THEN** a success notification pop-up appears with the response\
    **AND** if the response changes the credential status or update timestamp, the list section refreshes.
10. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I've opened the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **AND** I've clicked the "Refresh" icon button\
    **WHEN** the frontend calls the API POST /tier1/v2/participant/participantCredentials/refresh\
    **AND** the backend returns an error\
    **THEN** a failure notification pop-up appears.
11. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I've opened the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** the status of a ParticipantCredential is: "VALID" or "SUSPENDED")\
    **THEN** the related "Refresh" button is enabled.
12. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** I've opened the page /participant-utility/agent-configuration/keypair/{keypairId}\
    **AND** I've clicked the tab "ParticipantCredentials"\
    **WHEN** the status of a ParticipantCredential is "Revoked")\
    **THEN** the related "Refresh" button is disabled.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32441 - Participant - Installed credentials status (Extension)](../README.md) (Epic)

