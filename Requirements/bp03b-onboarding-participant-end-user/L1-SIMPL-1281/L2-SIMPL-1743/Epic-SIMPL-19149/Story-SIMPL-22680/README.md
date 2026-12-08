<!--
key: SIMPL-22680
type: Story
summary: "[EIDAS] Configure Keycloak service provider federation with eIDAS demo node by adding citizen country list"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19149]
created: 2025-12-31
updated: 2026-12-01
-->

# SIMPL-22680 - [EIDAS] Configure Keycloak service provider federation with eIDAS demo node by adding citizen country list

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-19149](../README.md) (Epic) › SIMPL-22680 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*In user story SIMPL-20254, we implemented the configuration parameters for the eIDAS Keycloak plugin, allowing IT administrators to set up the Service Provider configuration. In the subsequent user story SIMPL-20244, we introduced a country selection step where participant users must select their home country before being redirected to the appropriate Member State eIDAS node for authentication.*

*However, the current implementation does not provide IT administrators with control over which citizen countries are available for selection during the authentication flow. Different participant organisations and member states may have different requirements regarding which Member State nodes they support or wish to enable for their users. This user story introduces an additional administrative configuration field that allows IT Administrators to specify which citizen countries will be presented to users during the eIDAS authentication process.*

---

**As a**

user with IT administrative role in a Participant organisation, in charge of setting up its Simpl-Open Agent and managing the identity provider services in the organisation

**I want to**

configure the list of available citizen countries that users can select during eIDAS authentication

**So that**

I can control which Member State eIDAS nodes are accessible to my organisation's users

**Acceptance Criteria**

1. **GIVEN** that I am configuring the "eIDAS Demo" identity provider (from SIMPL-20254)\
    **WHEN** I navigate to the Service Provider configuration section\
    **THEN** I want to see a "Supported Citizen Countries" configuration field
2. **GIVEN** that the "Supported Citizen Countries" field is visible\
    **WHEN** I interact with the field\
    **THEN** I want to be able to select one or more countries from a list of available Member States (using ISO 3166-1 alpha-2 country codes with friendly names, e.g., "IT - Italy", "DE - Germany", "FR - France" and also some eIDAS demo countries, e.g., "CA - Country A", "CB - Country B", "CC- Country C")
3. **GIVEN** that I have not selected any citizen countries\
    **WHEN** I attempt to save the configuration\
    **THEN** I see a validation error message stating "At least one citizen country must be selected"
4. **GIVEN** that I have selected one or more citizen countries\
    **WHEN** I save the configuration\
    **THEN** the configuration is saved successfully\
    **AND** only the selected countries will be available for users to choose during the authentication flow (see SIMPL-20244)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19149 - Federate Simpl Tier1 Identity Provider with eIDAS eID](../README.md) (Epic)

