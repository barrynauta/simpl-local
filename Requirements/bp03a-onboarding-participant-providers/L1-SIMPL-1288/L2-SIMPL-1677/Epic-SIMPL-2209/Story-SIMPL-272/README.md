<!--
key: SIMPL-272
type: Story
summary: "[UI] Onboarding administration dashboard for users with NOTARY role – access granted"
status: Ready for DG Acceptance
priority: High
release: [Minor Release Q3-2024]
parents: [SIMPL-2209]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-272 - [UI] Onboarding administration dashboard for users with NOTARY role – access granted

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1677](../../README.md) (L2) › [SIMPL-2209](../README.md) (Epic) › SIMPL-272 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the NOTARY role

**I want to**

access the administration dashboard of the Public Dataspace Onboarding Site through keycloak configured into my agent (Tier 1)

**So that**

I can manage the onboarding requests

**Linked Sovereign X US ID:** ARU_US_031

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user with the NOTARY role, when I attempt to access the administration dashboard of the Public Dataspace Onboarding Site, I should be redirected to the keycloak login page configured into my agent (Tier 1).**
2. **Given that I am redirected to the keycloak login page, when I enter valid login credentials for my agent, I should be authenticated successfully.**
3. **Given that I am authenticated successfully by my agent, when I attempt to access the administration dashboard of the Public Dataspace Onboarding Site again, I should be granted access and directed to the main page or dashboard of the administration area.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2209 - Approving onboarding request procedure - UI](../README.md) (Epic)

