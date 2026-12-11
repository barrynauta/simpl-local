<!--
key: SIMPL-464
type: Epic
summary: Dataspace governance authority selects attributes for onboarded participant
status: Defined
priority: Medium
epic_name: Dataspace governance authority selects attributes for onboarded participant
impact_on: Business
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
release: [Minor Release Q3-2024]
parents: [SIMPL-1681]
children: [SIMPL-1148, SIMPL-1152]
created: 2024-05-28
updated: 2026-12-01
-->

# SIMPL-464 - Dataspace governance authority selects attributes for onboarded participant

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1286](../../README.md) (L1) › [SIMPL-1681](../README.md) (L2) › SIMPL-464 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Impact on: **Business** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Dataspace governance authority selects attributes for onboarded participant**

<!-- field: description -->
## Description

**As A**

dataspace governance authority

**I want,**

to select from the identity attributes list, the attributes to assign to the onboarded participant

**So that**

I can identify, for the new participant, its access to functionalities and assets.

**Acceptance Criteria**

1. Given that I want to approve the onboarding request of a participant **WHEN** I open the attribute list of the onboarding request **THEN** I should see the list of all the identity attributes of the dataspace and only the predefined attributes of the corresponding participant type
2. Given that I want to approve the onboarding request of a participant **WHEN** I open the attribute list of the onboarding request **THEN** I should be able to select or deselect any dataspace identity attribute, regardless of the preselected attributes

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1681 - Attribute selection](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-1148 - \[UI\] Onboarding administration dashboard for NOTARY role - viewing Identity Attributes for applicant partipant](Story-SIMPL-1148/README.md) (Story)
- 🔗 [SIMPL-1152 - \[UI\] Onboarding administration dashboard for NOTARY role - selecting Identity Attributes for applicant partipant](Story-SIMPL-1152/README.md) (Story)

