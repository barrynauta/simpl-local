<!--
key: SIMPL-5595
type: Story
summary: "[UI] Dataspace participant installs the newer credential"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
affected_release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2257]
created: 2024-10-02
updated: 2026-12-01
-->

# SIMPL-5595 - [UI] Dataspace participant installs the newer credential

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-5595 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

an applicant dataspace participant user with *Tier 2 setup administration* role *(ONBOARDER_M)*

**I want to**

install the credential over the credentials already installed into the agent

**So that**

I can update the credentials and continue to operate in the dataspace

**Acceptance Criteria**

1. **Given that the user is a dataspace participant with the ONBOARDER_M role and existing credentials are already installed in the agent, when the user uploads the new credentials, then the system should accept the upload even if existing credentials are already installed in the agent.**
2. **Given that the user is a dataspace participant with the ONBOARDER_M role and existing credentials are already installed in the agent, when the user uploads the new credentials, then the system should validate the credentials to ensure they are correct, valid, and compatible with the agent setup process.**
3. **Given that the user is a dataspace participant with the ONBOARDER_M role and existing credentials are already installed in the agent, when the new credentials are successfully uploaded and validated, then the system should complete the installation process, replacing the old credentials with the new ones and configuring the agent to continue normal operation for any participant user.**
4. **Given that the user is a dataspace participant with the ONBOARDER_M role and existing credentials are already installed in the agent, when the user uploads new credentials but they are invalid or incompatible with the agent setup process, then the system should display an error message, informing the user that the upload failed due to invalid credentials.**
5. **Given that the user is a dataspace participant with the ONBOARDER_M role and existing credentials are already installed in the agent, when the new credentials are successfully installed, then the system should display a confirmation message indicating that the credentials have been updated and the agent is ready for continued use in the dataspace.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

