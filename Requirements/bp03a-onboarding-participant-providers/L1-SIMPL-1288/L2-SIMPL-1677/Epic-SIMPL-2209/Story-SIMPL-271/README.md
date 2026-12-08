<!--
key: SIMPL-271
type: Story
summary: "[UI] Onboarding administration dashboard for users without NOTARY role – access denied"
status: Ready for DG Acceptance
priority: High
release: [Minor Release Q3-2024]
parents: [SIMPL-2209]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-271 - [UI] Onboarding administration dashboard for users without NOTARY role – access denied

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1677](../../README.md) (L2) › [SIMPL-2209](../README.md) (Epic) › SIMPL-271 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user without the NOTARY role

**I want to**

access the administration dashboard of the Public Dataspace Onboarding Site through keycloak configured into my agent (Tier 1)

**So that**

I cannot access the administration dashboard

**Linked Sovereign X US ID:** ARU_US_031

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user without the NOTARY role, when I attempt to access the administration dashboard of the Public Dataspace Onboarding Site, I should be redirected to the keycloak login page configured into my agent (Tier 1).**
2. **Given that I am redirected to the keycloak login page, when I enter valid login credentials for my agent, I should be authenticated successfully.**
3. **Given that I am authenticated successfully by my agent, when I attempt to access the administration dashboard of the Public Dataspace Onboarding Site again, I should be denied access and presented with an "access denied" message, indicating that I do not have the necessary permissions to access the dashboard.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2209 - Approving onboarding request procedure - UI](../README.md) (Epic)

