<!--
key: SIMPL-22682
type: Story
summary: "[EIDAS] Enforce Terms and Conditions Acceptance Before Storing User Data from eIDAS Authentication"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19149]
created: 2025-12-31
updated: 2026-12-01
-->

# SIMPL-22682 - [EIDAS] Enforce Terms and Conditions Acceptance Before Storing User Data from eIDAS Authentication

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-19149](../README.md) (Epic) › SIMPL-22682 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*In the previous user stories (SIMPL-20254 and related), we implemented the eIDAS federation through a custom Keycloak plugin that enables authentication via the demo eIDAS node. However, a known limitation of Keycloak's native terms and conditions feature is that it does not properly handle data storage for brokered identity providers. Specifically, when a user authenticates through an external identity provider like eIDAS and subsequently rejects the terms and conditions, Keycloak still creates and persists the user record in its database.*

*This behavior poses significant data protection and compliance concerns, as it means user data is stored without proper consent. Organizations subject to GDPR and other data protection regulations require that user data only be stored when explicit consent (via terms and conditions acceptance) has been obtained.*

*This user story extends the custom eIDAS Keycloak plugin to intercept the authentication flow and prevent user data from being persisted in the Keycloak database if the terms and conditions are not accepted.*

*The attached videos explain 1) how Keycloak built-in terms and conditions  feature works 2) the effect of terms and conditions feature on the login flow of keycloak*

---

**As a**

user with IT administrative role in a Participant organisation, in charge of managing the Keycloak instance and ensuring data protection compliance

**I want to**

prevent user data from eIDAS authentication from being stored in Keycloak if the user rejects the terms and conditions

**So that**

I can ensure compliance with data protection regulations and respect user consent decisions regarding their personal data

**Acceptance Criteria**

1. **GIVEN** that the eIDAS identity provider is configured and terms and conditions are enabled in Keycloak\
    **WHEN** a user successfully authenticates via eIDAS and accepts the terms and conditions\
    **THEN** the user account is created in the Keycloak database\
    **AND** the user is logged in successfully
2. **GIVEN** that a user has successfully authenticated via eIDAS\
    **WHEN** the user is presented with the terms and conditions page and clicks "Decline"\
    **THEN** no user record is created or stored in the Keycloak database
3. **GIVEN** that a user previously rejected the terms and conditions\
    **WHEN** the same user attempts to authenticate via eIDAS again\
    **THEN** the user is able to go through the full authentication flow again, including being presented with the terms and conditions
4. **GIVEN** that the eIDAS identity provider is configured and terms and conditions are NOT enabled in Keycloak\
    **WHEN** a user successfully authenticates via eIDAS\
    **THEN** terms and conditions page does is not shown to the user\
    **AND** the user account is created in the Keycloak database\
    **AND** user is logged in successfully

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19149 - Federate Simpl Tier1 Identity Provider with eIDAS eID](../README.md) (Epic)

