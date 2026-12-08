<!--
key: SIMPL-19583
type: Epic
summary: Dataspace Participant - Identity attributes assignment to roles
status: Defined
priority: Low
epic_name: Dataspace Participant - Identity attributes assignment to roles
impact_on: Requirements
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
parents: [SIMPL-1745]
children: [SIMPL-721, SIMPL-722, SIMPL-774, SIMPL-3909, SIMPL-4508, SIMPL-4509, SIMPL-6764, SIMPL-6765, SIMPL-17307, SIMPL-17960, SIMPL-19899, SIMPL-19900]
created: 2025-10-15
updated: 2026-12-01
-->

# SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles

> **Trace:** [BP03B · SIMPL-10766](../../../README.md) (L0) › [SIMPL-6116](../../README.md) (L1) › [SIMPL-1745](../README.md) (L2) › SIMPL-19583 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Impact on: **Requirements** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Dataspace Participant - Identity attributes assignment to roles**

<!-- field: description -->
## Description

*see this Confluence page for the definition of assignable identity attribute*

**As a**

dataspace participant,

**I want to**

select an assignable identity attribute and assign it to a role

**so that**

end users can inherit identity attributes through the roles assigned to them

**Acceptance Criteria**

1. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I select a role to configure\
    **THEN** I can assign assignable identity attributes to the role
2. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I select a role to configure\
    **THEN** I can unassign identity attributes from the role

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1745 - Roles management operations](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-721 - API to copy Identity Attributes assigned to a local role to another local role](Story-SIMPL-721/README.md) (Story)
- 🔗 [SIMPL-722 - API to remove identity attributes assignment to local roles](Story-SIMPL-722/README.md) (Story)
- 🔗 [SIMPL-774 - API for assign Identity Attributes to Roles](Story-SIMPL-774/README.md) (Story)
- 🔗 [SIMPL-3909 - \[UI\] Identity Attributes local copy information page](Story-SIMPL-3909/README.md) (Story)
- 🔗 [SIMPL-4508 - \[UI\] Identity Attributes local copy information page - filtering](Story-SIMPL-4508/README.md) (Story)
- 🔗 [SIMPL-4509 - \[UI\] Identity Attributes local copy information page - ordering](Story-SIMPL-4509/README.md) (Story)
- 🔗 [SIMPL-6764 - \[UI\] Agent role detail page](Story-SIMPL-6764/README.md) (Story)
- 🔗 [SIMPL-6765 - \[UI\] Editing assignment between roles and local identity attributes local copy](Story-SIMPL-6765/README.md) (Story)
- 🔗 [SIMPL-17307 - \[API\] Participant retrieves the list of dataspace identity attributes](Story-SIMPL-17307/README.md) (Story)
- 🔗 [SIMPL-17960 - \[UI\]\[REFACTOR\] Identity Attributes local copy information page](Story-SIMPL-17960/README.md) (Story)
- 🔗 [SIMPL-19899 - \[API\] \[IMPROVEMENT\] Participant retrieves the list of identity attributes assigned to the role](Story-SIMPL-19899/README.md) (Story)
- 🔗 [SIMPL-19900 - \[API\] \[IMPROVEMENT\] Participant updates the list of identity attributes assigned to a role](Story-SIMPL-19900/README.md) (Story)

