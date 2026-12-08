<!--
key: SIMPL-20244
type: Story
summary: "[EIDAS] End-User selects citizen country when logging in via eIDAS"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19149]
created: 2025-11-03
updated: 2026-12-01
-->

# SIMPL-20244 - [EIDAS] End-User selects citizen country when logging in via eIDAS

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-19149](../README.md) (Epic) › SIMPL-20244 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*In user story SIMPL-20254, we implemented the configuration parameters for the eIDAS Keycloak plugin. In user story SIMPL-20245, these parameters are used to properly redirect the user to the eIDAS demo node. While the configurations covered in SIMPL-20254 help construct the login request to the demo eIDAS node, the user must still select their citizen country to determine which Member State node will handle their authentication.*

*This user story describes an additional step that occurs between the "Login with eIDAS" user click and the actual login flow handled by the appropriate Member State node.*

---

**As a**

participant user, wanting to authenticate via eIDAS to a Simpl-Open agent as Simpl End-User or Applicant

**I want to**

Select my home country before the login flow is triggered

**So that**

I am redirected to my home country eIDAS node and use my national eID credentials

**Acceptance Criteria**

1. **GIVEN** that I am a participant user wanting to authenticate to a Simpl-Open agent\
    **AND** that the Keycloak eIDAS plugin has been configured (SIMPL-20254)\
    **WHEN** I click on the "Login with eIDAS" button in the Keycloak login page\
    **THEN** I am redirected to a page that shows the list of available countries (configured in SIMPL-22680)
2. **GIVEN** that I have been redirected to the list of available countries\
    **WHEN** I select the country\
    **AND** submit the selection\
    **THEN** I want to be redirected to the login flow pages of the Demo eIDAS node for the selected country (described in SIMPL-20245)
3. **GIVEN** that I have been redirected to the list of available countries\
    **WHEN** I open the page and do not select any country\
    **THEN** the submit button is disabled

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19149 - Federate Simpl Tier1 Identity Provider with eIDAS eID](../README.md) (Epic)

