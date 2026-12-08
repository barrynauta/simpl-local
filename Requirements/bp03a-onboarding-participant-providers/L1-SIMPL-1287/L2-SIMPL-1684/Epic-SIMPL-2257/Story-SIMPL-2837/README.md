<!--
key: SIMPL-2837
type: Story
summary: "[UI] Onboarded participant user initialize the local attribute copy"
status: DevTeam PBI is ready for Implementation check
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-2257]
created: 2024-07-15
updated: 2026-12-01
-->

# SIMPL-2837 - [UI] Onboarded participant user initialize the local attribute copy

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-2837 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

an applicant dataspace participant user with the ONBOARDER_M role, finalizing the credentials installation

**I want to**

during the credential installation trigger the downloading of the Identity Attributes to initialize the local copy of Identity Attributes storing them in the agent's \<User and Roles> component

**So that**

agent installation is completed and the local copy of Identity Attributes is present into the participant agent

**Acceptance Criteria:**

1. **Given that I am a user of an onboarded participant with the ONBOARDER_M role, when I access the agent setup process to install the credentials, the system should provide clear instructions on how to proceed with uploading the credentials.**
2. **Given the instructions provided, when I upload the credentials as instructed, the system should validate the credentials to ensure they are correct and compatible with the agent setup process.**
3. **Given that the credentials are successfully uploaded and validated, the system should complete the installation process, configuring the agent to enable functionalities for any participant user, and initialize the local copy of Identity Attributes by downloading and storing them in the agent's \<User and Roles> component.**
4. **Given that the installation process is complete, the system should have a local copy of Identity Attributes present in the participant agent's \<User and Roles> component.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

