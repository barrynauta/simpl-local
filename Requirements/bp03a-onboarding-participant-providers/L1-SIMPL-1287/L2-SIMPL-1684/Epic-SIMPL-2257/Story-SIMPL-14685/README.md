<!--
key: SIMPL-14685
type: Story
summary: "[API][IMPROVEMENT] Participant agent notifies the governance authority about the new credential before credential installation"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2257]
created: 2025-06-26
updated: 2026-12-01
-->

# SIMPL-14685 - [API][IMPROVEMENT] Participant agent notifies the governance authority about the new credential before credential installation

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-14685 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

*Dataspace Governance Authority* user with the Tier 2 setup administration (ONBOARDER_M) role, installing a new credential on the participant agent

**I want**

the identifier of the new credential to be sent to the Dataspace Governance Authority before installation

**So that**

the Dataspace Governance Authority is aware of the new credential and can store it as the active one for this participant

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** I initiate the installation of a new credential on the participant agent by invoking the POST /credentials endpoint\
    **WHEN** the credential installation begins\
    **THEN** the agent sends a PATCH /credentials request to the Dataspace Governance Authority\
    **AND** the request includes the credentialId corresponding to the credential being installed
2. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** the PATCH /credentials call returns HTTP 204 No Content\
    **WHEN** the participant agent receives the response\
    **THEN** the credential is successfully installed\
    **AND** the agent begins using the new credential for subsequent requests for communicating with the other members of the dataspace
3. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** the PATCH /credentials call fails\
    **WHEN** the participant agent receives the error response\
    **THEN** the credential is not installed\
    **AND** the agent continues operating with the previously active credential

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

