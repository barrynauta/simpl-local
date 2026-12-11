<!--
key: SIMPL-10590
type: Epic
summary: Governance Authority assigns identity attributes to participants
status: In Progress
priority: Low
epic_name: Governance Authority assigns identity attributes to participants
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [IAA]
parents: [SIMPL-12197]
children: [SIMPL-897, SIMPL-3237, SIMPL-3238, SIMPL-3239, SIMPL-3904, SIMPL-3905]
created: 2025-02-20
updated: 2026-12-01
-->

# SIMPL-10590 - Governance Authority assigns identity attributes to participants

> **Trace:** [SA03 · SIMPL-10778](../../../README.md) (L0) › [SIMPL-1292](../../README.md) (L1) › [SIMPL-12197](../README.md) (L2) › SIMPL-10590 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Governance Authority assigns identity attributes to participants**

<!-- field: description -->
## Description

**As A**

Dataspace governance authority,

**I want to**

manage identity based access policies for participants

**So that**

I can finetune the access to functionalities and assets of the participant

**Acceptance Criteria:**

1. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I retrieve the participant details\
    **THEN** I get all the currently assigned identity attributes of the selected participant
2. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I retrieve the participant details\
    **THEN** I get all the identity attributes of the dataspace that are not yet assigned to the selected participant
3. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I assign one or more identity attributes to a participant\
    **THEN** the assigned identity attributes are linked to the participant and reflected in their identity information
4. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I remove one or more identity attributes from a participant\
    **THEN** the identity attributes no longer affect the participant's authorization

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12197 - Governance Authority - Identity attributes assignment to participants](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-897 - Management API for assigning Identity Attributes to onboarded participants](Story-SIMPL-897/README.md) (Story)
- 🔗 [SIMPL-3237 - \[UI\] Participant detail page - identity attributes](Story-SIMPL-3237/README.md) (Story)
- 🔗 [SIMPL-3238 - \[UI\] Participant detail page - identity attributes ordering](Story-SIMPL-3238/README.md) (Story)
- 🔗 [SIMPL-3239 - \[UI\] Participant detail page - identity attributes - filtering](Story-SIMPL-3239/README.md) (Story)
- 🔗 [SIMPL-3904 - \[UI\] Participant detail page - Remove attributes](Story-SIMPL-3904/README.md) (Story)
- 🔗 [SIMPL-3905 - \[UI\] Participant detail page - Assign attributes](Story-SIMPL-3905/README.md) (Story)

