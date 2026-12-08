<!--
key: SIMPL-8227
type: Story
summary: "[UI] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10175]
created: 2024-12-04
updated: 2026-12-01
-->

# SIMPL-8227 - [UI] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-10174](../../README.md) (L2) › [SIMPL-10175](../README.md) (Epic) › SIMPL-8227 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role, managing the onboarding procedure templates, which are linked to participant types

**I want**

via UI, for each onboarding procedure template, to select identity attributes relevant to the type of participant

**So that**

when a participant applies by selecting a participant type, the corresponding identity attributes are suggested to the onboarding request approvers with NOTARY role.

**Acceptance Criteria**

1. **GIVEN** I am logged in as Tier 2 Authorization Manager (T2IAA_M) navigating to the details page of a newly created onboarding template for a given participant type **WHEN** I open the Identity Attributes tab **THEN** I should see an empty list of identity attributes **AND** an "Edit Attributes" button that allow me to add them to the template
2. **GIVEN** I am logged in as Tier 2 Authorization Manager (T2IAA_M) navigating to the details page of a newly created onboarding template for a given participant type **WHEN** I open the Identity Attributes tab and click the "Edit Attributes" button **THEN** I should see an empty list of identity attributes **AND** an "Add Attribute" button that allow me to add them to the template
3. **GIVEN** I am logged in as Tier 2 Authorization Manager (T2IAA_M) navigating to the Identity Attributes tab of an onboarding template for a given participant type **WHEN** I click the "Add Attribute" button **THEN** I should see a pop-up window that allows me to choose a subset of identity attributes pre-defined for the data space
4. **GIVEN I am logged in as Tier 2 Authorization Manager (T2IAA_M) navigating to the Identity Attributes tab of an onboarding template for a given participant type AND open the pop-up window with the list of available identity attributes WHEN I select one or more attributes and** I **click the add button THEN the popup closes and the attribute is added to the identity attributes of the onboarding template AND by clicking the SAVE button I confirm the selected attributes**
5. **GIVEN** I am logged in as Tier 2 Authorization Manager (T2IAA_M) navigating to the Identity Attributes tab of an onboarding template for a given participant type and seeing the list  of the identity attributes for the onboarding template **WHEN** I click on the "trash" icon to delete an identity attributes from the Onboarding Template and click the SAVE button to confirm **THEN** the deleted identity attributes will be unlinked from the onboarding procedure template and the Identity Attributes section switches in the read only state by showing the "Edit attributes" button

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10175 - Dataspace Governance authority links a subset of identity attributes to an onboarding procedure template](../README.md) (Epic)

