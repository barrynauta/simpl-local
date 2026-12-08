<!--
key: SIMPL-18288
type: Story
summary: "[UI] Dataspace Governance Authority user manages default automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11896]
created: 2025-09-12
updated: 2026-12-01
-->

# SIMPL-18288 - [UI] Dataspace Governance Authority user manages default automatic renewal configuration

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11896](../README.md) (Epic) › SIMPL-18288 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, accessing the Participant Management Page in the Dataspace Governance Authority agent

**I want to**

via a UI to view and update the default automatic renewal settings

**So that**

so that I can define a default timing for automatically renewing credentials of participants

**Acceptance Criteria:**

1. **GIVEN** I am logged in with the IATTR_M role\
    **WHEN** I access the onboarded participants list page\
    **THEN** I see an “Auto-renewal Settings” button in the top actions area.
2. **GIVEN** I am logged in with the IATTR_M role\
    **AND** I click “Auto-renewal Settings”\
    **WHEN** the configuration panel opens\
    **THEN** the page invokes GET /tier1/v2/participants/automaticRenewal\
    **AND** I see the current daysBeforeRenewal value pre-filled in an editable numeric field\
    **AND** I see the action of updating the configuration.
3. **GIVEN** I am logged in with IATTR_M\
    **AND** I click “Auto-renewal Settings”\
    **AND** the configuration panel opens\
    **WHEN** I change a valid daysBeforeRenewal (integer ≥ 0)\
    **AND** I click Save\
    **THEN** the page invokes PUT /tier1/v2/participants/automaticRenewal\
    **AND** the request payload is an application/json with the daysBeforeRenewal equal to the value inputted\
    **AND** on success, the panel reflects the updated value and displays a success message.
4. **GIVEN** I am logged in with IATTR_M\
    **AND** I click “Auto-renewal Settings”\
    **AND** the configuration panel opens\
    **WHEN** I change a valid daysBeforeRenewal (integer ≥ 0)\
    **AND** I click Save\
    **THEN** the page invokes PUT /tier1/v2/participants/automaticRenewal\
    **AND** the request payload is an application/json with the daysBeforeRenewal equal to the value inputted\
    **AND** on failure, the page displays an error message.
5. **GIVEN** I am logged in with IATTR_M\
    **AND** the panel is open\
    **WHEN** I close it\
    **THEN** I return to the onboarded participants list.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11896 - Dataspace Governance Authority - Setting up auto renewal policy for credentials](../README.md) (Epic)

