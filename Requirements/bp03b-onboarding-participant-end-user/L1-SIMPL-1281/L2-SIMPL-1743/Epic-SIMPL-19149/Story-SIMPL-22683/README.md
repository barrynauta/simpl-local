<!--
key: SIMPL-22683
type: Story
summary: "[EIDAS] Specialized eIDAS Identity Providers for Natural and Legal Persons"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19149]
created: 2025-12-31
updated: 2026-12-01
-->

# SIMPL-22683 - [EIDAS] Specialized eIDAS Identity Providers for Natural and Legal Persons

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-19149](../README.md) (Epic) › SIMPL-22683 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves SIMPL-20254 by allowing to configure separate identity provider for Natural and Legal Persons.*

*The initial implementation of the eIDAS plugin allows for either Natural Person or Legal Person authentication, but not both at the same time. This is because a single provider configuration cannot support the distinct attribute sets required for both entity types without violating eIDAS specifications.*

*To provide full flexibility to Simpl-Open Agents, we are introducing two specialized Identity Provider types. This enables IT administrators to configure and activate both login methods concurrently. Users will then be able to choose the specific identity type (Citizen or Organization) they wish to use when accessing the agent.*

---

**As a**

user with IT administrative role in a Participant organisation, in charge of setting up its Simpl-Open Agent and managing the identity provider services in the organisation

**I want to**

configure two separate eIDAS Identity Providers within the same Keycloak instance**:** one for Natural Persons and one for Legal Persons

**So that**

I can offer my users the choice to authenticate either as a citizen or as a legal entity, each with its own specific set of required attributes.

**Acceptance Criteria**

1. **GIVEN** that I am in the Keycloak "Identity Providers" section\
    **WHEN** I open the "Add provider" list\
    **THEN** I should see two distinct options: "eIDAS Natural Person" and "eIDAS Legal Person", replacing the previous generic "eIDAS Demo" provider
2. **GIVEN** that I select the "eIDAS Natural Person" provider\
    **WHEN** I configure the Mandatory and Optional Attributes\
    **THEN** the selection list must only contain eIDAS Natural Person attributes (e.g., Current Family Name, Current Given Name, Date of Birth, Person Identifier).
3. **GIVEN** that I select the "eIDAS Legal Person" provider\
    **WHEN** I configure the Mandatory and Optional Attributes\
    **THEN** the selection list must only contain eIDAS Legal Person attributes (e.g., Legal Name, Legal Person Identifier, VAT Registration Number).
4. **GIVEN** that both a Natural Person and a Legal Person provider have been configured\
    **WHEN** a user navigates to the Keycloak login page\
    **THEN** they should see two distinct authentication buttons depending on the configured alias, for example: "Login with eIDAS (Citizen)" and  "Login with eIDAS (Organisation/Legal)"

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19149 - Federate Simpl Tier1 Identity Provider with eIDAS eID](../README.md) (Epic)

