<!--
key: SIMPL-11896
type: Epic
summary: Dataspace Governance Authority - Setting up auto renewal policy for credentials
status: Defined
priority: Medium
epic_name: Dataspace Governance Authority - Setting up auto renewal policy for credentials
impact_on: Business
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [IAA]
parents: [SIMPL-10572]
children: [SIMPL-17687, SIMPL-17688, SIMPL-17689, SIMPL-17690, SIMPL-17702, SIMPL-17705, SIMPL-17707, SIMPL-17710, SIMPL-18288, SIMPL-18291, SIMPL-18330]
created: 2025-04-01
updated: 2026-12-01
-->

# SIMPL-11896 - Dataspace Governance Authority - Setting up auto renewal policy for credentials

> **Trace:** [SA03 · SIMPL-10778](../../../README.md) (L0) › [SIMPL-1292](../../README.md) (L1) › [SIMPL-10572](../README.md) (L2) › SIMPL-11896 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Impact on: **Business** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Dataspace Governance Authority - Setting up auto renewal policy for credentials**

<!-- field: description -->
## Description

**As A**

Dataspace governance authority

**I want to**

automate the renewal of credentials for selected dataspace participants

**So that**

I can ensure continuous participation without needing to manually track credential expirations, reducing operational overhead and risk of unintended disruptions

**Acceptance Criteria:**

1. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I review a participant’s credentials details\
    **THEN** I can see whether automatic credential renewal is configured and its current status
2. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I define or update the parameters for automatic credential renewal for a participant\
    **THEN** the automatic credential renewal configuration reflects the new values and will govern future renewals accordingly
3. **GIVEN** that the automatic credential renewal configuration is active for a participant\
    **WHEN** the defined renewal configuration condition is satisfied\
    **THEN** a new credential is issued automatically, enabling uninterrupted participation
4. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I choose to reset or disable the automatic renewal configuration for a participant\
    **THEN** credential renewal must be handled manually from that point forward

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10572 - Governance Authority - Credentials actions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-17687 - \[API\] Dataspace Governance Authority user retrieves the default automatic renewal configuration](Story-SIMPL-17687/README.md) (Story)
- 🔗 [SIMPL-17688 - \[API\] Dataspace Participant agent creates the default automatic renewal configuration](Story-SIMPL-17688/README.md) (Story)
- 🔗 [SIMPL-17689 - \[API\] Dataspace Governance Authority user updates the default automatic renewal configuration](Story-SIMPL-17689/README.md) (Story)
- 🔗 [SIMPL-17690 - \[API\] Dataspace Participant agent deletes the default automatic renewal configuration](Story-SIMPL-17690/README.md) (Story)
- 🔗 [SIMPL-17702 - \[API\] Dataspace Governance Authority user retrieves a participant's automatic renewal configuration](Story-SIMPL-17702/README.md) (Story)
- 🔗 [SIMPL-17705 - \[API\] Dataspace Governance Authority user creates a participant's automatic renewal configuration](Story-SIMPL-17705/README.md) (Story)
- 🔗 [SIMPL-17707 - \[API\] Dataspace Governance Authority user updates a participant's automatic renewal configuration](Story-SIMPL-17707/README.md) (Story)
- 🔗 [SIMPL-17710 - \[API\] Dataspace Governance Authority user deletes a participant's automatic renewal configuration](Story-SIMPL-17710/README.md) (Story)
- 🔗 [SIMPL-18288 - \[UI\] Dataspace Governance Authority user manages default automatic renewal configuration](Story-SIMPL-18288/README.md) (Story)
- 🔗 [SIMPL-18291 - \[UI\] Dataspace Governance Authority user manages participant-scoped automatic renewal configuration](Story-SIMPL-18291/README.md) (Story)
- 🔗 [SIMPL-18330 - \[API\] Background service issuing renewed credentials](Story-SIMPL-18330/README.md) (Story)

