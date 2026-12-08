<!--
key: SIMPL-479
type: Story
summary: "[UI] Verify secure connection to Dataspace Governance Authority"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-462]
created: 2024-05-28
updated: 2026-12-01
-->

# SIMPL-479 - [UI] Verify secure connection to Dataspace Governance Authority

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1687](../../README.md) (L2) › [SIMPL-462](../README.md) (Epic) › SIMPL-479 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an onboarded participant without any specific role, navigating on the "/echo" service

**I want to**

see that my connection to the dataspace governance authority is secure

**So that**

the output displays the credentials information installed inside my agent and connection status information, ensuring that the security is provided by mTLS connection.

**Acceptance Criteria**:

1. **Given that I am an onboarded participant user without a specific role and that I am navigating to the "/echo" service, then I should see an indicator showing that the connection to the dataspace governance authority is secured by an mTLS connection**
2. **Given that I am an onboarded participant user without a specific role and that I am navigating to the "/echo" service, then I should see the identity attributes assigned by the dataspace governance authority.**
3. **Given that I am an onboarded participant user without a specific role and that I am navigating to the "/echo" service, then I should see the correct credential details (e.g., OU, CN and assigned identity attributes) displayed.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-462 - Tier2 credential status page](../README.md) (Epic)

