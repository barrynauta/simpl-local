<!--
key: SIMPL-284
type: Story
summary: "[UI] Dataspace participant agent user with specific role request the own agent \"/echo\" service"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-462]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-284 - [UI] Dataspace participant agent user with specific role request the own agent "/echo" service

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1687](../../README.md) (L2) › [SIMPL-462](../README.md) (Epic) › SIMPL-284 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an onboarded participant with the CATALOG_R role

**I want to**

retrieve the output of my agent "/echo" service

**So that**

The response will show all information contained in my user credentials (Tier1), displaying the CATALOG_R role and my participant identity attributes (Tier2), displaying the DATA_CONSUMER identity attribute

**Linked Sovereign X US ID:** none

**Acceptance Criteria:**

1. **Given that I am a user of an onboarded participant when I navigate to my agent's "/echo" webpage, the page should load without any errors or issues.**
2. **Given that I am on the "/echo" webpage of my agent, the page should display all information contained within my identity token like my user credentials (CATALOG_R tier 1 role),  my participant identity attributes (DATA_CONSUMER tier 2 identity attribute), my username and email address.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-462 - Tier2 credential status page](../README.md) (Epic)

