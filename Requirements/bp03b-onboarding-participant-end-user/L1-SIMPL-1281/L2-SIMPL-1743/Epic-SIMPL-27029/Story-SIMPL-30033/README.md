<!--
key: SIMPL-30033
type: Story
summary: "[UI] Participant updates a trusted issuer for Tier 1 SSI Authentication"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-10
updated: 2026-12-01
-->

# SIMPL-30033 - [UI] Participant updates a trusted issuer for Tier 1 SSI Authentication

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30033 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open End User with the Tier 1 user management role (T1UAR_M), responsible for managing users inside a Simpl-Open agent

**I want to**

via UI, edit and update an existing trusted Verifiable Credential (VC) issuer configuration

**so that**

I can modify its details and credential queries when the issuer parameters or requirements change

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled (verified by the value verifiableCredentialAuthenticationEnabled = true returned by the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)\
    **WHEN** I open the page to update an existing trusted issuer (passing the issuer ID parameter)\
    **THEN** the frontend fetches the current configuration details via the GET /tier1/v2/trustedIssuers/{trustedIssuersId} API\
    **AND** I see a form prepopulated with the retrieved data containing:\
    *Trusted issuer name* (input field, string, mandatory, min length 3, max length 255)\
    *Issuer URI* (input field, string, mandatory, max 2000 characters)\
    *Key ID* (input field,  string, optional, max 254 characters)\
    *Credential Query* (textarea, mandatory, max 4000 characters, **must** be a valid JSON)\
    *Status* (read-only displaying the current status: ENABLED or DISABLED)  (note that a button to update the configuration status is intentionally omitted in this view)\
    **AND** I see a disabled Save button by default (until changes are made)\
    **AND** I see a "Back" button to return to the List Page (SIMPL-30031)
2. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled (verified by the value verifiableCredentialAuthenticationEnabled = true returned by the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)\
    **WHEN** I open the page to update an existing trusted issuer\
    **AND** the frontend calls the GET /tier1/v2/trustedIssuers/{trustedIssuersId} API to fetches the current configuration details\
    **AND** the backend returns an error\
    **THEN** the user is redirected back to the trusted issuers list page (SIMPL-30031)\
    **AND** a notification pop-up appears with the response (failure).
3. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I open the page to update an existing trusted issuer\
    **WHEN** I inspect the form fields\
    **THEN** near each field label I see an info icon that, on hover, shows a descriptive help message:\
    *Trusted issuer name*: "Human readable name of the issuer"\
    *Issuer URI*: "The URI (a DID or HTTP URL) of the trusted issuer"\
    *Key ID*: "The identifier of the trusted issuer's signing public key"\
    *Credential Query*: "A query that allows the Verifier to request Presentations that match the query. The Wallet evaluates the query against the Credentials it holds and returns Presentations matching the query. The query is a JSON object. The verifier service used is $verifierServiceType. The query language is $acceptedCredentialQueryLanguage. Documentation is available at: $verifierServiceDocumentationUrl" (the system dynamically fetches and replaces the placeholders (*$verifierServiceType*, *$acceptedCredentialQueryLanguage*, *$verifierServiceDocumentationUrl*) in the text using the data from the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)
4. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the page to update an existing trusted issuer\
    **WHEN** I modify any of the editable fields, ensuring all mandatory fields respect their formatting and length requirements, including a valid JSON format in the Credential Query field\
    **THEN** the Save button becomes enabled.
5. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **WHEN** I save the updated trusted issuer configuration\
    **AND** the frontend calls the PATCH /tier1/v2/trustedIssuers/{trustedIssuersId} API including the updated user input data\
    **AND** the backend returns successfully\
    **THEN** the frontend redirects the user to the trusted issuers list page\
    **AND** after the redirect, a notification pop-up appears with the response (success).
6. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **WHEN** I save the updated trusted issuer configuration\
    **AND** the frontend calls the PATCH /tier1/v2/trustedIssuers/{trustedIssuersId} API including the updated user input data\
    **AND** the backend returns an error\
    **THEN** a notification pop-up appears with the response (failure).
7. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is disabled (verified by the value verifiableCredentialAuthenticationEnabled = false returned by the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)\
    **WHEN** I attempt to open the page to update an existing trusted issuer\
    **THEN** I see an information page stating "Management of Trusted Issuers and accepted credentials for verifiable credential authentication is disabled"
8. **GIVEN** that I am not logged in with the T1UAR_M role\
    **WHEN** I attempt to open the page to update an existing trusted issuer\
    **THEN** I see the "Role Restricted Access" page\
    **AND** a message stating "Access denied. Your role does not grant permission to view this content."
9. **GIVEN** that I am not logged in\
    **WHEN** I attempt to open the page to update an existing trusted issuer\
    **THEN** I am redirected to the agent login page.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

