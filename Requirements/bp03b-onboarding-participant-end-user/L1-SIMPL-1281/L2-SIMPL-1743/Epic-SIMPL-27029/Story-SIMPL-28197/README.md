<!--
key: SIMPL-28197
type: Story
summary: "[SSI TIER 1] Configure Keycloak service provider federation with SSI Verifier Service"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-05-28
updated: 2026-12-01
-->

# SIMPL-28197 - [SSI TIER 1] Configure Keycloak service provider federation with SSI Verifier Service

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-28197 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*The federation with the SSI Verifier Service will be implemented through a custom Keycloak plugin that enables the configuration of a new identity broker within the Keycloak UI. During login, users will be prompted to select their preferred authentication mechanism. If "Verifiable Credential" is chosen, the authentication process will be performed by the SSI Verifier Service.*

---

**As a**

user with IT administrative role in a Participant organisation, in charge of setting up its Simpl-Open Agent and managing the identity provider services in the organisation

**I want to**

Configure the plugin that enables the federation with SSI Verifier Service

**so that**

I can enable Verifiable Credentials authentication for the users of my agent

**Acceptance Criteria**

1. **GIVEN** that the SSI custom authentication provider is installed into my Keycloak instance\
    **WHEN** I navigate to the Identity Providers configuration section \
    **THEN** I want to see the "OpenID for Verifiable Presentation" identity provider
2. **GIVEN** that the "OpenID for Verifiable Presentation" identity provider is visible\
    **WHEN** I click the identity provider name\
    **THEN** I want to insert the Service Provider configuration used to accept a specific Verifiable Credential and save the configuration\
    **SSI Verifier Service endpoint:** The HTTP URL of the SSI Verifier Service\
    **SSI Verifier Service type:** a string that defines the chosen SSI Verifier Service selected among the available (1)\
    **Accepted Verifiable Credential Configuration**: a JSON array (with at least one element) that contains the parameters required to initiate a presentation session. Each element in the array must be an object with the following structure:\
    id (string): A unique identifier for the credential query\
    displayName (string): The label displayed to the user when selecting which credential to present\
    query (JSON object): The specific query definition required by the verifier service. Refer to the [documentation](https://docs.walt.id/community-stack/verifier2/credential-verification/vc-oid4vp) for detailed query syntax and examples.\
    **AND** a pop-up notification showing the success of the save operation
3. **GIVEN** that any of the required attributes is not set or is not in a valid format\
    **WHEN** the user saves the configuration\
    **THEN** a pop-up notification showing the details of the validation error appears
4. **GIVEN** that the "OpenID for Verifiable Presentation" identity provider configuration has been saved\
    **WHEN** the user is redirected to the login page of Keycloak\
    **THEN** I see a button that allows me to log in using a Verifiable Credential

(1) The only option available initially will be walt.id. This design allows for extension in the future, guidelines for extension will be provided. (The configuration adapter for walt.id is defined in SIMPL-29302).

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

