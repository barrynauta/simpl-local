<!--
key: SIMPL-30035
type: Story
summary: "[UI] Participant views the details of a trusted issuer for Tier1 SSI Authentication"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-10
updated: 2026-12-01
-->

# SIMPL-30035 - [UI] Participant views the details of a trusted issuer for Tier1 SSI Authentication

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30035 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open End User with the Tier 1 user management role (T1UAR_M)

**I want to**

via UI, view the full read-only details of a configured trusted Verifiable Credential (VC) issuer, with options to change its status or delete it

**so that**

I can inspect its active parameters, review the configured credential query, and perform lifecycle actions like activation, deactivation, or deletion

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled (verified by the value verifiableCredentialAuthenticationEnabled = true returned by the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)\
    **WHEN** I open the detail page of a trusted issuer (passing the issuer ID parameter)\
    **THEN** the system calls the GET /tier1/v2/trustedIssuers/{id} API to retrieve the issuer data\
    **AND** the page displays all attributes in a read-only layout:\
    *Trusted issuer name*\
    *Issuer URI*\
    *Key ID*\
    *Credential Query* (rendered as a syntax-highlighted or formatted, uneditable JSON block)\
    *Status* (label displaying the current status: ENABLED or DISABLED)\
    *Creation Date* (formatted date)\
    *Update Date* (formatted date)\
    **AND** the page provides action buttons:\
    "Disable/Enable", to enable/disable the trusted issuer configuration (the button opens the usual modal with the reason - calls the API: SIMPL-30092)\
    "Delete", to delete the trusted issuer configuration (the button opens a modal for confirmation - calls the API SIMPL-30091)\
    "Back", to return to the List Page (SIMPL-30031)
2. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled (verified by the value verifiableCredentialAuthenticationEnabled = true returned by the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)\
    **WHEN** I open the detail page of a trusted issuer (passing the issuer ID parameter)\
    **AND** the system calls the GET /tier1/v2/trustedIssuers/{id} API to retrieve the issuer data\
    **AND** the backend returns an error\
    **THEN** the user is redirected back to the trusted issuers list page\
    **AND** a notification pop-up appears with the response (failure).
3. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the trusted issuer detail page\
    **WHEN** I click the "Disable/Enable" button\
    **THEN** a modal pop-up appears asking me to confirm the action (e.g., "Please provide a reason for the disable action" or "Please provide a reason for the enable action")\
    **AND** the modal contains a mandatory text field to provide a "Reason" for the status modification (min length 3, max length 500 characters)\
    **AND** the confirmation button inside the modal remains disabled until a valid reason is filled.
4. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I have opened the "Disable/Enable" modal and filled in a valid reason\
    **WHEN** I click the confirm button inside the modal\
    **THEN** the frontend calls the PATCH /tier1/v2/trustedIssuers/{id}/status API passing the new status value and the reason string\
    **AND** the modal closes, the detail page refreshes with the updated status and update timestamp, and a notification pop-up appears (success or failure).
5. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the trusted issuer detail page\
    **WHEN** the status of the trusted issuer is "ENABLED"\
    **THEN** the delete button is disabled
6. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the trusted issuer detail page\
    **WHEN** the status of the trusted issuer is "DISABLED"\
    **THEN** the delete button is enabled\*\*
7. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the trusted issuer detail page\
    **AND** the delete button is enabled\
    **WHEN** I click the "Delete" button\
    **THEN** a confirmation modal pop-up appears stating "Are you sure you want to delete the configuration?"
8. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I have opened the "Delete" confirmation modal\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the DELETE /tier1/v2/trustedIssuers/{id} API\
    **AND** the backend returns successfully\
    **THEN** the user is redirected back to the trusted issuers list page\
    **AND** a notification pop-up appears with the response (success).
9. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I have opened the "Delete" confirmation modal\
    **WHEN** I click the confirm button inside the modal\
    **AND** the frontend calls the DELETE /tier1/v2/trustedIssuers/{id} API\
    **AND** the backend returns an error\
    **THEN** a notification pop-up appears with the response (failure).
10. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is disabled (verified by the value verifiableCredentialAuthenticationEnabled = false returned by the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)\
    **WHEN** I attempt to open the detail page of a trusted issuer\
    **THEN** I see an information page stating "Management of Trusted Issuers and accepted credentials for verifiable credential authentication is disabled"
11. **GIVEN** that I am not logged in with the T1UAR_M role\
    **WHEN** I attempt to open the detail page of a trusted issuer\
    **THEN** I see the "Role Restricted Access" page\
    **AND** a message stating "Access denied. Your role does not grant permission to view this content."
12. **GIVEN** that I am not logged in\
    **WHEN** I attempt to open the detail page of a trusted issuer\
    **THEN** I am redirected to the agent login page.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

