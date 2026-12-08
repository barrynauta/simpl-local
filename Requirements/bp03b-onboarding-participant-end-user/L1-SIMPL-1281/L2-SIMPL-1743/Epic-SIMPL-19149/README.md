<!--
key: SIMPL-19149
type: Epic
summary: Federate Simpl Tier1 Identity Provider with eIDAS eID
status: Defined
priority: Low
epic_name: Federate Simpl Tier1 Identity Provider with eIDAS eID
requirement_type: [Functional]
parents: [SIMPL-1743]
children: [SIMPL-20244, SIMPL-20245, SIMPL-20254, SIMPL-22680, SIMPL-22682, SIMPL-22683]
created: 2025-10-06
updated: 2026-12-01
-->

# SIMPL-19149 - Federate Simpl Tier1 Identity Provider with eIDAS eID

> **Trace:** [BP03B · SIMPL-10766](../../../README.md) (L0) › [SIMPL-1281](../../README.md) (L1) › [SIMPL-1743](../README.md) (L2) › SIMPL-19149 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Federate Simpl Tier1 Identity Provider with eIDAS eID**

<!-- field: description -->
## Description

***As a***

user with IT administrative role in a Participant organization, in charge of setting up its Simpl-Open Agent and managing the identity provider services in the organization,

***I want to***

configure the federation of Simpl-Open agent with eIDAS eID

***So that***

I can enable cross-border recognition and allow End-users to authenticate in Simpl-Open and be onboarded in the data space using their national eID identity.

**Acceptance Criteria**

1. **GIVEN** I am logged in as a user with IT administrative roles for operational management\
    **WHEN** I configure the eIDAS eID federation for the organization\
    **THEN** the federation configuration is validated and established
2. **GIVEN** the eIDAS eID federation is active\
    **WHEN** an end-user attempts to authenticate using their national eID identity\
    **THEN** the user is successfully authenticated into the Simpl-Open Agent

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1743 - Identity provider federation initialisation](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-20244 - \[EIDAS\] End-User selects citizen country when logging in via eIDAS](Story-SIMPL-20244/README.md) (Story)
- 🔗 [SIMPL-20245 - End-User logs in into eIDAS demo node](Story-SIMPL-20245/README.md) (Story)
- 🔗 [SIMPL-20254 - Configure Keycloak service provider federation with eIDAS demo node](Story-SIMPL-20254/README.md) (Story)
- 🔗 [SIMPL-22680 - \[EIDAS\] Configure Keycloak service provider federation with eIDAS demo node by adding citizen country list](Story-SIMPL-22680/README.md) (Story)
- 🔗 [SIMPL-22682 - \[EIDAS\] Enforce Terms and Conditions Acceptance Before Storing User Data from eIDAS Authentication](Story-SIMPL-22682/README.md) (Story)
- 🔗 [SIMPL-22683 - \[EIDAS\] Specialized eIDAS Identity Providers for Natural and Legal Persons](Story-SIMPL-22683/README.md) (Story)

