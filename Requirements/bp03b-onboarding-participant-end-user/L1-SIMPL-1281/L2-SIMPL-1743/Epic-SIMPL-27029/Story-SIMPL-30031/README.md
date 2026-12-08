<!--
key: SIMPL-30031
type: Story
summary: "[UI] Participant lists trusted issuers for Tier 1 SSI Authentication"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-10
updated: 2026-12-01
-->

# SIMPL-30031 - [UI] Participant lists trusted issuers for Tier 1 SSI Authentication

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30031 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open End User with the Tier 1 user management role (T1UAR_M)

**I want to**

via UI, view and filter the list of trusted Verifiable Credential (VC) issuers configured within the system

**so that**

I have a clear overview of the trusted issuers accepted by my agent and can properly manage them

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled (verified by the value verifiableCredentialAuthenticationEnabled = true returned by the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)\
    **AND** no trusted issuers have been configured before\
    **WHEN** I open the page to list trusted issuers\
    **THEN** I see a message stating "There are no trusted issuers currently available. To configure a new trusted issuer click the button below and fill in the required information."\
    **AND** I see a button to configure/create a new trusted issuer  (redirects to SIMPL-30024).
2. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** trusted issuers have been configured in the past\
    **WHEN** I open the page to list trusted issuers\
    **THEN** the page displays a paginated table with the following column headers: "Name" "Issuer URI" "Status" "Creation Date" "Update Date" "Actions".
3. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** trusted issuers have been configured in the past\
    **WHEN** I open the page to list trusted issuers\
    **THEN** the table displays a paginated list of trusted issuers fetched via the GET /tier1/v2/trustedIssuers API, supporting page and pageSize parameters\
    **AND** for each item, it maps the response values to their respective columns:\
    *Name* -> name\
    *Issuer URI* -> issuerUri\
    *Status* -> status (displayed as a visual status: ENABLED or DISABLED)\
    *Creation Date* -> creationTimestamp (formatted date)\
    *Update Date* -> updateTimestamp (formatted date)\
    **AND** the "Actions" column contains:\
    an icon to navigate to the trusted issuer edit page (redirects to SIMPL-30033)\
    an icon to navigate to the trusted issuer detail page (redirects to SIMPL-30035)\
    an icon to enable/disable the trusted issuer configuration (the button opens the usual modal with the reason - calls the API: SIMPL-30092)\
    an icon to delete the trusted issuer configuration (the button opens a confirmation modal - calls the API SIMPL-30091)
4. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **WHEN** I open the page to list trusted issuers\
    **AND** I specify search filters (using the usual filter component):\
    *Name* (input field executing a partial match mapped to the name query param)\
    *Issuer URI* (input field executing a partial match mapped to the issuerUri query param)\
    *Status* (single-select dropdown supporting ENABLED or DISABLED mapped to the status query param)\
    **THEN** the system calls GET /tier1/v2/trustedIssuers passing the chosen query parameters and updates the table to display only the matching items.
5. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **WHEN** I filter the trusted issuers list\
    **AND** the API returns an empty array for items\
    **THEN** a message is shown inside the table body: "No data to display".
6. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** trusted issuers have been configured in the past\
    **WHEN** I open the page to list trusted issuers\
    **AND** the frontend fetches trusted issuers via the GET /tier1/v2/trustedIssuers API\
    **AND** the backend returns an error\
    **AND** a notification pop-up appears (failure).
7. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **WHEN** I select a column header to sort the table\
    **THEN** the system updates the sort query parameter in the GET /tier1/v2/trustedIssuers call according to the selected property:\
    *Name* -> issuerName / -issuerName\
    *Issuer URI* -> issuerUri / -issuerUri\
    *Status* -> status / -status\
    *Creation Date* -> creationTimestamp / -creationTimestamp\
    *Update Date* -> updateTimestamp / -updateTimestamp\
    **AND** the table items refresh reflecting the requested order.
8. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the page that lists the trusted issuers\
    **WHEN** I click the "Disable/Enable" icon button\
    **THEN** a modal pop-up appears asking me to confirm the action (e.g. "Please provide a reason for the disable action" or "Please provide a reason for the enable action")\
    **AND** the modal contains a mandatory text field to provide a "Reason" for the status modification (min length 3, max length 500 characters)\
    **AND** the confirmation button inside the modal remains disabled until a valid reason is filled.
9. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I have opened the "Disable/Enable" modal and filled in a valid reason\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the PATCH /tier1/v2/trustedIssuers/{id}/status API passing the new status value and the reason string\
    **AND** the backend returns successfully\
    **THEN** the modal closes\
    **AND** the list page refreshes with the updated status and update timestamp\
    **AND** a success notification pop-up appears.
10. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I have opened the "Disable/Enable" modal and filled in a valid reason\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the PATCH /tier1/v2/trustedIssuers/{id}/status API passing the new status value and the reason string\
    **AND** the backend returns an error\
    **THEN** the modal closes\
    **AND** a notification pop-up appears (failure).
11. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the page that lists the trusted issuers\
    **AND** the delete button of the selected trusted issuer is enabled\
    **WHEN** I click the "Delete" icon button\
    **THEN** a confirmation modal pop-up appears stating "Are you sure you want to delete the configuration?"
12. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the page that lists the trusted issuers\
    **AND** I have opened the "Delete" confirmation modal\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the DELETE /tier1/v2/trustedIssuers/{id} API\
    **AND** the backend returns successfully\
    **THEN** the modal closes\
    **AND** the list page refreshes\
    **AND** a notification pop-up appears with the response (success).
13. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the page that lists the trusted issuers\
    **AND** I have opened the "Delete" confirmation modal\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the DELETE /tier1/v2/trustedIssuers/{id} API\
    **AND** the backend returns an error\
    **THEN** the modal closes\
    **AND** the list page refreshes\
    **AND** a notification pop-up appears with the response (failure).
14. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the page that lists the trusted issuers\
    **WHEN** the status of a trusted issuer is "ENABLED"\
    **THEN** the related delete button is disabled
15. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the page that lists the trusted issuers\
    **WHEN** the status of a trusted issuer is "DISABLED" \
    **THEN** the related delete button is enabled
16. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is disabled (verified by the value verifiableCredentialAuthenticationEnabled = false returned by the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)\
    **WHEN** I attempt to open the page to list trusted issuers\
    **THEN** I see an information page stating "Management of Trusted Issuers and accepted credentials for verifiable credential authentication is disabled".
17. **GIVEN** that I am not logged in with the T1UAR_M role\
    **WHEN** I attempt to open the page to list trusted issuers\
    **THEN** I see the "Role Restricted Access" page\
    **AND** a message stating "Access denied. Your role does not grant permission to view this content."
18. **GIVEN** that I am not logged in\
    **WHEN** I attempt to open the page to list trusted issuers\
    **THEN** I am redirected to the agent login page.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

