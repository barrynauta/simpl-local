<!--
key: SIMPL-18911
type: Story
summary: "[UI][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-24264]
created: 2025-10-02
updated: 2026-12-01
-->

# SIMPL-18911 - [UI][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-10173](../../README.md) (L2) › [SIMPL-24264](../README.md) (Epic) › SIMPL-18911 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority end user with the T2IAA_M (Tier 2 authorization manager) role, viewing the documents tab of an onboarding procedure template

**I want**

the UI to prevent me from deleting a document template if it is used by an onboarding validation rule

**So that**

I can make an informed decision by first deleting or modifying the rules before deleting the linked document

**Acceptance Criteria**

1. **GIVEN** that I am authenticated with the T2IAA_M (Tier 2 authorization manager) role\
    **AND** a document template of an onboarding procedure template is linked to a validation rule\
    **WHEN** I try to delete a document template from the onboarding procedure\
    **THEN** I see a message stating that the document cannot be deleted because it is linked to one or more validation rules

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24264 - Governance authority deletes validation rules used in existing onboarding requests](../README.md) (Epic)

