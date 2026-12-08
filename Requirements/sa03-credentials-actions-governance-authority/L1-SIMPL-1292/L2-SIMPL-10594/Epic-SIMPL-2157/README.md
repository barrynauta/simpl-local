<!--
key: SIMPL-2157
type: Epic
summary: Participant - Installed credentials status
status: In Progress
priority: Low
epic_name: Participant - Installed credentials status
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
parents: [SIMPL-10594]
children: [SIMPL-10539, SIMPL-12869, SIMPL-13084, SIMPL-13088, SIMPL-13681, SIMPL-13952, SIMPL-13953, SIMPL-13962, SIMPL-14444, SIMPL-15655, SIMPL-15656, SIMPL-15662, SIMPL-17522, SIMPL-17761, SIMPL-17948]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2157 - Participant - Installed credentials status

> **Trace:** [SA03 · SIMPL-10778](../../../README.md) (L0) › [SIMPL-1292](../../README.md) (L1) › [SIMPL-10594](../README.md) (L2) › SIMPL-2157 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Participant - Installed credentials status**

<!-- field: description -->
## Description

**As A**

dataspace participant

**I want to**

view the status of the credentials installed in the agent

**So that**

I can ensure my agent is properly credentialed and ready to operate within the dataspace.

**Acceptance Criteria:**

1. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I review the agent’s credential information\
    **THEN** I can understand the current operational status of each credential
2. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I have multiple credentials\
    **THEN** I can identify which one is currently in use for dataspace communication
3. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** automatic renewal is configured\
    **THEN** I can view the next scheduled renewal to anticipate upcoming changes

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10594 - Participant - Credential Renewal and Deployment](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-10539 - \[API\] Dataspace participant verify credentials](Story-SIMPL-10539/README.md) (Story)
- 🔗 [SIMPL-12869 - \[UI\] Participant accessing the keypairs and credentials settings page](Story-SIMPL-12869/README.md) (Story)
- 🔗 [SIMPL-13084 - \[UI\] Participant ordering the keypair list](Story-SIMPL-13084/README.md) (Story)
- 🔗 [SIMPL-13088 - \[UI\] Participant agent filters the keypair list](Story-SIMPL-13088/README.md) (Story)
- 🔗 [SIMPL-13681 - \[API\] Dataspace Participant agent retrieves the active keypair](Story-SIMPL-13681/README.md) (Story)
- 🔗 [SIMPL-13952 - \[API\] Dataspace participant retrieves current keypair encryption algorithm](Story-SIMPL-13952/README.md) (Story)
- 🔗 [SIMPL-13953 - \[API\] Dataspace participant checks for active keypair](Story-SIMPL-13953/README.md) (Story)
- 🔗 [SIMPL-13962 - \[API\] Dataspace participant retrieves credentials associated with a keypair](Story-SIMPL-13962/README.md) (Story)
- 🔗 [SIMPL-14444 - \[API\] Participant agent retrieves its own issued credentials](Story-SIMPL-14444/README.md) (Story)
- 🔗 [SIMPL-15655 - \[UI\] Participant views keypair details from the list](Story-SIMPL-15655/README.md) (Story)
- 🔗 [SIMPL-15656 - \[UI\] Participant sorts credentials bound to a keypair](Story-SIMPL-15656/README.md) (Story)
- 🔗 [SIMPL-15662 - \[UI\] Participant filters credentials bound to a keypair](Story-SIMPL-15662/README.md) (Story)
- 🔗 [SIMPL-17522 - \[API\] Dataspace Participant agent retrieves current agent participant details](Story-SIMPL-17522/README.md) (Story)
- 🔗 [SIMPL-17761 - \[UI\]\[IMPROVEMENT\] Participant views keypair details with credentialId column](Story-SIMPL-17761/README.md) (Story)
- 🔗 [SIMPL-17948 - \[UI\]\[REFACTOR\] Participant views keypair details from the list](Story-SIMPL-17948/README.md) (Story)

