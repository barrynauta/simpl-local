<!--
key: SIMPL-30024
type: Story
summary: "[UI] Participant configures a new trusted issuer and VC for Tier 1 SSI Authentication"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-10
updated: 2026-12-01
-->

# SIMPL-30024 - [UI] Participant configures a new trusted issuer and VC for Tier 1 SSI Authentication

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30024 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open End User users with the Tier 1 user management role (T1UAR_M)

**I want to**

via UI, add a trusted Verifiable Credential (VC) issuer and configure the accepted credential type using a credential query

**so that**

end users who own a credential issued by that trusted issuer can authenticate within Simpl-Open using that accepted credential

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled (verified by the value verifiableCredentialAuthenticationEnabled = true returned by the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)\
    **WHEN** I open the page to configure a new trusted issuer\
    **THEN** I see a form that contains:\
    *Trusted issuer name* (input field, mandatory, min length 3, max length 255)\
    *Issuer URI* that identifies the issuer assertion type (input field, mandatory, max 2000 characters)\
    *Key ID* that identifies the trusted issuer's signing public key (input field, optional, max 254 characters)\
    *Credential Query* that allows the Verifier to request Presentations matching the query (textarea, mandatory, max 4000 characters, **must** be a valid JSON)\
    **AND** I see a disabled "Save" button by default\
    **AND** I see a "Back" button to return to the List Page (SIMPL-30031)
2. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I open the page to configure a new trusted issuer\
    **WHEN** I inspect the form fields\
    **THEN** near each field label I see an info icon that, on hover, shows a descriptive help message:\
    *Trusted issuer name*: "Human readable name of the issuer"\
    *Issuer URI*: "The URI (a DID or HTTP URL) of the trusted issuer"\
    *Key ID*: "The identifier of the trusted issuer's signing public key"\
    *Credential Query*: "A query that allows the Verifier to request Presentations that match the query. The Wallet evaluates the query against the Credentials it holds and returns Presentations matching the query. The query is a JSON object. The verifier service used is $verifierServiceType. The query language is $acceptedCredentialQueryLanguage. Documentation is available at: $verifierServiceDocumentationUrl" (the system dynamically fetches and replaces the placeholders (*$verifierServiceType*, *$acceptedCredentialQueryLanguage*, *$verifierServiceDocumentationUrl*) in the text using the data from the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)
3. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **AND** I am on the page to configure a new trusted issuer\
    **WHEN** I fill all the mandatory fields according to their formatting and length requirements, including a valid JSON format in the Credential Query field\
    **THEN** the Submit button becomes enabled.
4. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **WHEN** I submit the new trusted issuer configuration\
    **THEN** the frontend calls the POST /tier1/v2/trustedIssuers API including the user input data\
    **AND** the back-end returns successfully\
    **AND** the frontend redirects the user to the trusted issuers list page\
    **AND** after the redirect, a notification pop-up appears with the response (success).
5. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is enabled\
    **WHEN** I submit the new trusted issuer configuration\
    **THEN** the frontend calls the POST /tier1/v2/trustedIssuers API including the user input data\
    **AND** the back-end returns an error\
    **AND** a notification pop-up appears with the response (failure)
6. **GIVEN** that I am logged in with the T1UAR_M role\
    **AND** verifiable credential authentication is disabled (verified by the value verifiableCredentialAuthenticationEnabled = false returned by the GET /tier1/v2/trustedIssuers/verifierServiceConfiguration API)\
    **WHEN** I attempt to open the page to configure a new trusted issuer\
    **THEN** I see an information page stating "*Management of Trusted Issuers and accepted credentials for verifiable credential authentication is disabled*"
7. **GIVEN** that I am not logged in with the T1UAR_M role\
    **WHEN** I attempt to open the page to configure a new trusted issuer\
    **THEN** I see the "*Role Restricted Access*" page\
    **AND** a message stating "*Access denied. Your role does not grant permission to view this content.*"
8. **GIVEN** that I am not logged in\
    **WHEN** I attempt to open the page to configure a new trusted issuer\
    **THEN** I am redirected to the agent login page.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

