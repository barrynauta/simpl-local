<!--
key: SIMPL-281
type: Story
summary: "[UI] Onboarded participant user initialize the credentials installation (Tier2)"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-2260]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-281 - [UI] Onboarded participant user initialize the credentials installation (Tier2)

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1686](../../README.md) (L2) › [SIMPL-2260](../README.md) (Epic) › SIMPL-281 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

an applicant dataspace participant user with the ONBOARDER_M role

**I want to**

use any agent functionality without credentials installed

**So that**

it will be possible to me to install the credentials from the finalization of the onboarding procedure

**Linked Sovereign X US ID:** ARU_US_089

**Acceptance Criteria:**

1. **Given that I am a user of a not yet onboarded participant with the ONBOARDER_M role, when I access the agent functionality without credentials installed, the system should detect the absence of credentials and prompt me to initialize the credentials installation process.**
2. **Given the prompt to initialize the credentials installation process, when I proceed, the system should present me with an upload form where I can upload the credentials received from the onboarding procedure.**
3. **Given the upload form for initializing credentials installation, when I submit the form with the uploaded credentials, the system should validate the credentials and initiate the installation process.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2260 - Applicant participant installs the received credentials](../README.md) (Epic)

