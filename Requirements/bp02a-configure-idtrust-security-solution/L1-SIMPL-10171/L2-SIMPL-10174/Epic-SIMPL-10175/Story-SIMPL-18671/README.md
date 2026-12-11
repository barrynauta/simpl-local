<!--
key: SIMPL-18671
type: Story
summary: "[UI] [IMPROVEMENT] Participant detail page - Assign attributes"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10175]
created: 2025-09-24
updated: 2026-12-01
-->

# SIMPL-18671 - [UI] [IMPROVEMENT] Participant detail page - Assign attributes

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-10174](../../README.md) (L2) › [SIMPL-10175](../README.md) (Epic) › SIMPL-18671 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*Epic is SIMPL-10590, not updated due to the lack of permissions. PSO to update it during review.*

*This story improves the process of assigning identity attributes to participants on the participant details page. It modifies the behaviour described in SIMPL-3905 and aligns with the behaviour described for onboarding procedure templates SIMPL-8227, ensuring consistency. See the attached video to see how the page works on the onboarding procedure templates, the same behaviour will apply for the participant details page.*

**As A**

user with *Tier 2 identity attributes manager* role in the Dataspace Governance Authority, in the Participants Management page, viewing a participant's detail information page

**I want to**

via UI, add Identity Attributes to the participant

**So that**

I can manage the assignment of Identity Attributes to participants

**Acceptance Criteria**

1. **GIVEN** I am logged in as Tier 2 identity attributes manager (IATTR_M), navigating to the details page of a participant **WHEN** I click the "Edit Attributes" button **THEN** I should see an empty list of identity attributes **AND** an "Add Attribute" button that allows me to add them to the participant
2. **GIVEN** I am logged in as Tier 2 identity attributes manager (IATTR_M), navigating to the details page of a participant **WHEN** I click the "Add Attribute" button **THEN** I should see a pop-up window that allows me to choose a subset of identity attributes pre-defined for the data space
3. **GIVEN** I am logged in as Tier 2 identity attributes manager (IATTR_M), navigating to the details page of a participant **AND** open the pop-up window with the list of available identity attributes **WHEN** I select one or more attributes and I click the add button **THEN** the popup closes and the attribute is added to the identity attributes of the participant **AND** by clicking the SAVE button I confirm the selected attributes
4. **GIVEN** I am logged in as Tier 2 identity attributes manager (IATTR_M) navigating to the details page of a participant **AND** seeing the list  of the identity attributes for the participant **WHEN** I click on the "trash" icon to delete an identity attribute and click the SAVE button to confirm **THEN** the deleted identity attributes will be unlinked from the participant and the Identity Attributes section switches in the read only state by showing the "Edit attributes" button

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10175 - Dataspace Governance authority links a subset of identity attributes to an onboarding procedure template](../README.md) (Epic)

