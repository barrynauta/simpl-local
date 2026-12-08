<!--
key: SIMPL-255
type: Story
summary: "[UI] Onboarding administration dashboard - access denied"
status: Ready for DG Acceptance
priority: High
release: [Minor Release Q3-2024]
parents: [SIMPL-2175]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-255 - [UI] Onboarding administration dashboard - access denied

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-3995](../../README.md) (L2) › [SIMPL-2175](../README.md) (Epic) › SIMPL-255 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user without the T2IAA_M role

**I want to**

access the administration dashboard of the Public Dataspace Onboarding Site through keycloak configured into my agent (Tier 1)

**So that**

I cannot see into the administration dashboard

**Linked Sovereign X US ID**: ARU_US_001

**Acceptance Criteria:**

1. **A dataspace governance authority user accesses the keycloak login page for the public dataspace onboarding site by clicking on the login button.**
2. **A dataspace governance authority user fills the login form composed of username and password**
3. **A dataspace governance authority user without T2IAA_M role access to the administration panel of the Public Dataspace Onboarding Site is rejected.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2175 - Onboarding Process Governance Framework - resources/documents](../README.md) (Epic)

