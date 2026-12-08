<!--
key: SIMPL-280
type: Story
summary: "[UI] Onboarded participant user access agent functionalities without credentials installed"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-2260]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-280 - [UI] Onboarded participant user access agent functionalities without credentials installed

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1686](../../README.md) (L2) › [SIMPL-2260](../README.md) (Epic) › SIMPL-280 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

an applicant dataspace participant user without the ONBOARDER_M role

**I want to**

use any agent functionality without credentials installed

**So that**

I'm denied to use the agent.

**Linked Sovereign X US ID:** ARU_US_089

**Acceptance Criteria:**

1. **Given that I am a user of a not yet onboarded participant without the ONBOARDER_M role, when I attempt to access any agent functionality, the system should detect the absence of installed credentials.**
2. **Given the absence of installed credentials, when I try to use any agent functionality, the system should display a clear and informative message indicating that the agent credentials are not installed.**\*\*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2260 - Applicant participant installs the received credentials](../README.md) (Epic)

