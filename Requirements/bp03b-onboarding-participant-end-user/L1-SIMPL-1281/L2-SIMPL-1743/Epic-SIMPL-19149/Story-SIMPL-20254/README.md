<!--
key: SIMPL-20254
type: Story
summary: Configure Keycloak service provider federation with eIDAS demo node
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19149]
created: 2025-11-03
updated: 2026-12-01
-->

# SIMPL-20254 - Configure Keycloak service provider federation with eIDAS demo node

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-19149](../README.md) (Epic) › SIMPL-20254 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*The federation with the demo eIDAS node will be implemented through a custom Keycloak plugin that enables the configuration of a new identity broker within the Keycloak UI. During login, users will be prompted to select their preferred authentication mechanism. If eIDAS is chosen, the authentication process will be proxied to the demo eIDAS node.*

---

**As a**

user with IT administrative role in a Participant organisation, in charge of setting up its Simpl-Open Agent and managing the identity provider services in the organisation

**I want to**

Configure the plugin that enables the federation with eIDAS demo node

**so that**

I can enable eIDAS authentication for the users of my agent

**Acceptance Criteria**

1. **GIVEN** that the eIDAS custom authentication provider is installed into my Keycloak instance\
    **WHEN** I navigate to the Identity Providers configuration section \
    **THEN** I want to see the "eIDAS Demo" identity provider
2. **GIVEN** that the "eIDAS Demo" identity provider is visible\
    **WHEN** I click the identity provider name\
    **THEN** I want to insert the following Service Provider configuration and save the configuration\
    **Client ID (required):** the ID of the service provider that will be used as part of the request from the service provider to the eIDAS connectors\
    **Service Provider Country (required)**: The country code of the Service Provider (ISO 3166-1 alpha-2, e.g., IT for Italy, DE for Germany, or demo values such as CA, CB).\
    **Specific Connector URL (required)**: The HTTP URL of the country "specific connector", the user will be redirected here to initiate the eIDAS login flow \
    **Level of Assurance (LoA) (required):** Indicates the required trust level for electronic identities, from A (highest) through E (lowest). This determines the security and confidence required by the service provider for authentication.\
    **Comparison of LoA (required)**: Logic for matching assurance level, with the following options: “minimum” to accept users with LoA equal to or higher than the configured value,“exact”  to accept only users whose LoA exactly matches the configured value.\
    **Provider Type (required):** "public" for public institutions, "private" for private organisations.\
    **Mandatory Attributes (required):** the identity attributes that either the Natural Person or the Legal Person MUST acknowledge to share with the service provider upon login (*See [eIDAS attribute profile](https://ec.europa.eu/digital-building-blocks/sites/display/DIGITAL/eID+Profile?preview=/467109280/817168535/eIDAS%20SAML%20Attribute%20Profile%20v1.4.1_final.pdf) for an overview of the eIDAS attributes and their friendly name)*\
    **Optional Attributes**: the identity attributes that either Natural Person or the Legal Person SHOULD acknowledge to share with the service provider upon login (*See [eIDAS attribute profile](https://ec.europa.eu/digital-building-blocks/sites/display/DIGITAL/eID+Profile?preview=/467109280/817168535/eIDAS%20SAML%20Attribute%20Profile%20v1.4.1_final.pdf) for an overview of the eIDAS attributes and their friendly name).*
3. **GIVEN** that any of the Mandatory Attributes and Optional Attributes contain both Natural Person and Legal Person attributes\
    **WHEN** the user saves the configuration\
    **THEN** I see a pop-up with the message "Please specify either natural person or legal person attributes, not a combination of both"
4. **GIVEN** that any of the required attributes is not set or is not in a valid format\
    **WHEN** the user saves the configuration\
    **THEN** a pop-up showing the details of the validation error appears
5. **GIVEN** that the "eIDAS Demo" identity provider configuration has been saved\
    **WHEN** the user is redirected to the login page of Keycloak\
    **THEN** I see a button that allows me to log in using eIDAS

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19149 - Federate Simpl Tier1 Identity Provider with eIDAS eID](../README.md) (Epic)

