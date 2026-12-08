<!--
key: SIMPL-11365
type: Epic
summary: Dataspace governance authority selects attributes before approving the onboarding request
status: Defined
priority: Medium
epic_name: Dataspace governance authority selects attributes before approving the onboarding request
impact_on: Business
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
release: [Minor Release Q3-2024]
parents: [SIMPL-1681]
children: [SIMPL-7929, SIMPL-8228]
created: 2025-03-19
updated: 2026-12-01
-->

# SIMPL-11365 - Dataspace governance authority selects attributes before approving the onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1286](../../README.md) (L1) › [SIMPL-1681](../README.md) (L2) › SIMPL-11365 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Impact on: **Business** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Dataspace governance authority selects attributes before approving the onboarding request**

<!-- field: description -->
## Description

*Once implemented, this epic will replace SIMPL-464. While in SIMPL-464 the predefined identity attributes are fetched from the Security Attributes Provider component and are based on the participant type, this Epics aims to describe that the predefined identity attributes are now linked directly to the onboarding procedure template, and the APIs and UIs have to be modified accordingly.*

*This Epic also clarifies that the identity attributes are not selected for an onboarded participant, but are selected on the onboarding request before its approval.*

*See \[REDACTED\] for technical details.*

---

**As a**

Dataspace Governance Authority

**I want**

to be able to select any identity attribute defined in the data space, while also being aware of the predefined attributes for the related onboarding procedure template. I want the selected Identity Attributes to be assigned to the participant on approval of the onboarding request

**So that**

I can finetune the access to functionalities and assets of the participant once fully onboarded

**Acceptance Criteria**

1. **GIVEN** that an applicant has submitted an onboarding request for approval **WHEN** I review the onboarding request **THEN** I should be able to consult the predefined attributes from the corresponding onboarding procedure template (SIMPL-10175)
2. **GIVEN** that an applicant has submitted an onboarding request for approval **WHEN** I review the identity attributes associated with the onboarding request **THEN** I should be able to select or deselect any dataspace identity attribute, regardless of the preselected attributes
3. **GIVEN** that I have selected the Identity attributes while reviewing the onboarding request, **WHEN** I approve the request **THEN** the selected Identity Attributes are assigned to the participant

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1681 - Attribute selection](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-7929 - \[API\] Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request](Story-SIMPL-7929/README.md) (Story)
- 🔗 [SIMPL-8228 - \[UI\] Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request](Story-SIMPL-8228/README.md) (Story)

