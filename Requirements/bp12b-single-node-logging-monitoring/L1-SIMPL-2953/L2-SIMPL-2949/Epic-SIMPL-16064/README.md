<!--
key: SIMPL-16064
type: Epic
summary: Participant logs credential actions
status: Defined
priority: Medium
epic_name: Participant logs credential actions
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [IAA]
parents: [SIMPL-2949]
children: [SIMPL-18664, SIMPL-18694, SIMPL-19506]
created: 2025-07-28
updated: 2026-12-01
-->

# SIMPL-16064 - Participant logs credential actions

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2953](../../README.md) (L1) › [SIMPL-2949](../README.md) (L2) › SIMPL-16064 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Participant logs credential actions**

<!-- field: description -->
## Description

**As a**

Dataspace participant agent

**I want to**

automatically store a business log every time a new credential is installed on the agent.

The business log includes the following extra information:

- the reason behind the credential installation on the agent

**So that**

I can track the history of credential changes and verify correct operation

**Acceptance Criteria:**

1. **GIVEN** that I am a dataspace participant agent user with the appropriate role\
    **WHEN** I successfully install a new credential\
    **THEN** a business log of the installation is created\
    **AND** the created business log contains the reason as extra information

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2949 - A Participant logs business actions when they are performed](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18664 - \[API\]\[IMPROVEMENT\] Participant provides a reason when uploading a credential](Story-SIMPL-18664/README.md) (Story)
- 🔗 [SIMPL-18694 - \[UI\]\[IMPROVEMENT\] Participant provides a reason when uploading and installing credentials](Story-SIMPL-18694/README.md) (Story)
- 🔗 [SIMPL-19506 - \[UI\]\[IMPROVEMENT\] Participant provides a reason when installing a credential from the keypair detail view](Story-SIMPL-19506/README.md) (Story)

