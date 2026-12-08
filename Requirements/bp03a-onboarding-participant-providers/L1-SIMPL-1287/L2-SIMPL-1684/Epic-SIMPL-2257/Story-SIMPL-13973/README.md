<!--
key: SIMPL-13973
type: Story
summary: "[UI] Participant setting up the agent for the first time - install credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2257]
created: 2025-06-05
updated: 2026-12-01
-->

# SIMPL-13973 - [UI] Participant setting up the agent for the first time - install credentials

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-13973 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story focuses on the third and final step of the agent setup wizard: "Install Credential". It assumes that the participant agent has:*

- *At least one keypair already created/imported,*
- *A CSR already generated from one of those keypairs,*
- *A credential file issued by the Dataspace Governance Authority as a result of a successful onboarding request.*

*The goal is to allow the ONBOARDER_M user to upload the issued credential into the agent using a simple interface. Once the credential is installed, the agent setup is complete, and the wizard is no longer shown.*

*This step finalises the configuration, enabling the agent to securely communicate and authenticate within the dataspace.*

**As a**

user of an onboarded participant with the Tier 2 setup administration (ONBOARDER_M) role, navigating to the participant configuration setting page after exporting the certificate signing request and having the credential issued by the Dataspace Governance Authority after the approval of the onboarding request

**I want to**

access, via a UI, the agent setup wizard, permitting me to install the credential

**So that**

I can start securely interacting with other participants in the dataspace

**Acceptance Criteria**:

1. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** a CSR has already been generated for a keypair\
    **AND** no credential is installed in the agent\
    **WHEN** I access the participant configuration setting page\
    **THEN** the agent setup wizard is shown\
    **AND** the "Install Credential" step is selected and active
2. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** I am on the "Install Credential" step of the setup wizard\
    **THEN** I see a form to upload a credential file\
    **AND** I see a description indicating that the credential must be issued by the Dataspace Governance Authority
3. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** I am on the "Install Credential" step\
    **AND** I have selected a valid credential file\
    **WHEN** I confirm the upload\
    **THEN** the credential is validated and stored in the agent
4. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** I access the participant configuration setting page\
    **WHEN** the agent has an active keypair\
    **THEN** the setup wizard is no longer displayed when revisiting the configuration setting page
5. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** I am on the "Install Credential" step\
    **WHEN** I navigate back\
    **THEN** I can return to the "CSR" step of the wizard
6. **GIVEN** I am not authenticated\
    **WHEN** I attempt to access the participant configuration setting page\
    **THEN** I am shown a 401 Unauthorized landing page
7. **GIVEN** I am authenticated but not assigned the ONBOARDER_M role\
    **WHEN** I attempt to access the participant configuration setting page\
    **THEN** I am shown a 403 Forbidden landing page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

