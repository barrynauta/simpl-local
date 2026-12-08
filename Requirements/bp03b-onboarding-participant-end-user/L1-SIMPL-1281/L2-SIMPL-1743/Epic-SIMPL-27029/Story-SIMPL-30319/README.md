<!--
key: SIMPL-30319
type: Story
summary: "[IMPROVEMENT][SSI TIER 1] Keycloak service provider federation with SSI Verifier Service can loads the configuration from user-roles"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-17
updated: 2026-12-01
-->

# SIMPL-30319 - [IMPROVEMENT][SSI TIER 1] Keycloak service provider federation with SSI Verifier Service can loads the configuration from user-roles

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30319 (Story)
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

1. UPDATES AC2 of SIMPL-28197\
    **GIVEN** that the "OpenID for Verifiable Presentation" identity provider is visible\
    **WHEN** I click the identity provider name\
    **THEN** I want to insert the Service Provider configuration used to accept a specific Verifiable Credential and save the configuration \
    *SSI Verifier Service endpoint***:** The HTTP URL of the SSI Verifier Service\
    *SSI Verifier Service type:* a string that defines the chosen SSI Verifier Service selected among the available from a drop down list (1)\
    *users-roles endpoint:* The HTTP URL of the users-roles component. This endpoint is used by the SPI to retrieve the data required to construct the Accepted Verifiable Credential Configuration (as defined in SIMPL-28197) (2)\
    **AND** a successful notification pop-up appears

(1) The only option available initially will be walt.id. This design allows for extension in the future, guidelines for extension will be provided. (The configuration adapter for walt.id is defined in SIMPL-29302).

(2) "Check Accepted Verifiable Credentials Configuration on save" toggle usage: when disabled, only a formal check of the URL in the "Users and Roles Endpoint" field is done. If enabled, the accepted credentials configuration is fetched from the Users and Roles service (see "Users and Roles Endpoint" field) and validated immediately during save of the SPI configuration (e.g. to check for potential connection errors).

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

