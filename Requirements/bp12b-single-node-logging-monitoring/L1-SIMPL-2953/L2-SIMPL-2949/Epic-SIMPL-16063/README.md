<!--
key: SIMPL-16063
type: Epic
summary: Governance Authority logs credential actions
status: Defined
priority: Medium
epic_name: Governance Authority logs credential actions
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [IAA]
parents: [SIMPL-2949]
children: [SIMPL-18637, SIMPL-18647, SIMPL-18650, SIMPL-18656, SIMPL-18657, SIMPL-18699, SIMPL-19507, SIMPL-19512, SIMPL-19531, SIMPL-19821, SIMPL-19823]
created: 2025-07-28
updated: 2026-12-01
-->

# SIMPL-16063 - Governance Authority logs credential actions

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2953](../../README.md) (L1) › [SIMPL-2949](../README.md) (L2) › SIMPL-16063 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Governance Authority logs credential actions**

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority

**I want to**

automatically store a business log of all revocation, suspension, reactivation and issuing operations performed on any participant's credentials.

The business log includes the following extra information:

- the reason behind the specific action made by the Dataspace Governance Authority

**So that**

I can ensure accountability and traceability of credential lifecycle management

**Acceptance Criteria:**

1. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I revoke the credential of a participant\
    **THEN** a business log of the revocation is created\
    **AND** the created business log contains the reasons as extra information
2. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I suspend the credential of a participant\
    **THEN** a business log of the suspension is created\
    **AND** the created business log contains the reasons as extra information
3. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I reactivate the credential of a participant\
    **THEN** a business log of the reactivation is created\
    **AND** the created business log contains the reasons as extra information
4. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I issue a new credential to a participant\
    **THEN** a business log of the reactivation is created\
    **AND** the created business log contains the reasons as extra information

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2949 - A Participant logs business actions when they are performed](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18637 - \[API\]\[IMPROVEMENT\] Dataspace Governance Authority provides a reason when issuing a credential](Story-SIMPL-18637/README.md) (Story)
- 🔗 [SIMPL-18647 - \[API\]\[IMPROVEMENT\] Dataspace Governance Authority provides a reason when changing a credential status](Story-SIMPL-18647/README.md) (Story)
- 🔗 [SIMPL-18650 - \[API\]\[IMPROVEMENT\] Dataspace Governance Authority provides a reason when updating a participant's automatic renewal configuration](Story-SIMPL-18650/README.md) (Story)
- 🔗 [SIMPL-18656 - \[API\]\[IMPROVEMENT\] Dataspace Governance Authority provides a reason when creating a participant's automatic renewal configuration](Story-SIMPL-18656/README.md) (Story)
- 🔗 [SIMPL-18657 - \[API\]\[IMPROVEMENT\] Dataspace Governance Authority provides a reason when deleting a participant's automatic renewal configuration](Story-SIMPL-18657/README.md) (Story)
- 🔗 [SIMPL-18699 - \[UI\]\[IMPROVEMENT\] Dataspace Governance Authority user provides a reason when managing participant-scoped automatic renewal configuration](Story-SIMPL-18699/README.md) (Story)
- 🔗 [SIMPL-19507 - \[UI\]\[IMPROVEMENT\] Dataspace Governance Authority provides a reason when managing credentials from the table](Story-SIMPL-19507/README.md) (Story)
- 🔗 [SIMPL-19512 - \[UI\]\[IMPROVEMENT\] Dataspace Governance Authority provides a reason when suspending or reactivating a participant](Story-SIMPL-19512/README.md) (Story)
- 🔗 [SIMPL-19531 - \[UI\]\[IMPROVEMENT\] Dataspace Governance Authority provides a reason when renewing a participant's credentials](Story-SIMPL-19531/README.md) (Story)
- 🔗 [SIMPL-19821 - \[UI\]\[IMPROVEMENT\] Dataspace Governance Authority provides a reason when revoking a participant's credentials from the participant list](Story-SIMPL-19821/README.md) (Story)
- 🔗 [SIMPL-19823 - \[UI\]\[IMPROVEMENT\] Dataspace Governance Authority provides a reason when revoking, suspending, or reactivating a participant's active credentials](Story-SIMPL-19823/README.md) (Story)

