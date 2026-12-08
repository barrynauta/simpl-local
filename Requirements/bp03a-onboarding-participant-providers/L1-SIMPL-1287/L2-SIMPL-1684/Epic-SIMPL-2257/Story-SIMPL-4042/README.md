<!--
key: SIMPL-4042
type: Story
summary: "[UI] Onboarded participant agent communicates keycloak public key to Dataspace Governance Authority"
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2257]
created: 2024-08-28
updated: 2026-12-01
-->

# SIMPL-4042 - [UI] Onboarded participant agent communicates keycloak public key to Dataspace Governance Authority

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-4042 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

an applicant dataspace participant user with the ONBOARDER_M role, finalizing the credentials installation

**I want to**

during the credential installation communicate to the Dataspace Governance Authority the public key of the local keycloak realm

**So that**

agent installation is completed and the Dataspace Governance Authority can store the public key as a participant information

**Acceptance Criteria:**

1. **Given that I am a user of an onboarded participant with the ONBOARDER_M role, when I access the agent setup process to install the credentials, the system should provide clear instructions on how to proceed with uploading the credentials.**
2. **Given the instructions provided, when I upload the credentials as instructed, the system should validate the credentials to ensure they are correct and compatible with the agent setup process.**
3. **Given that the credentials are successfully uploaded and validated, the system should complete the installation process, configuring the agent to enable functionalities for any participant user, and send the public key of the local keycloack realm to the Dataspace Governace Authority participant.**\*\*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

