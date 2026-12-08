<!--
key: SIMPL-15669
type: Story
summary: "[UI][IMPROVEMENT] Participant agent verifies credential validity via OCSP before installation"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2257]
created: 2025-07-15
updated: 2026-12-01
-->

# SIMPL-15669 - [UI][IMPROVEMENT] Participant agent verifies credential validity via OCSP before installation

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-15669 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority user with the Tier 2 setup administration (ONBOARDER_M) role, installing a new credential on the participant agent

**I want**

the participant agent to perform an OCSP check against the Dataspace Governance Authority's Identity Provider before installing the new credential

**So that**

the agent ensures the credential is still active and valid at the moment of installation

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** I have selected a credential for installation on the participant agent\
    **WHEN** the installation process begins\
    **THEN** the agent performs an OCSP check against the Identity Provider of the Dataspace Governance Authority
2. **GIVEN** that the OCSP response confirms the credential is still active\
    **WHEN** the OCSP check completes\
    **THEN** the installation process continues normally
3. **GIVEN** that the OCSP response indicates the credential is not valid\
    **WHEN** the agent receives the OCSP result\
    **THEN** the credential installation process is immediately aborted\
    **AND** an error message is shown to the user
4. **GIVEN** that the credential fails the OCSP check\
    **WHEN** the installation is aborted\
    **THEN** the agent continues operating using the previously installed credential without any change in its current identification state

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

