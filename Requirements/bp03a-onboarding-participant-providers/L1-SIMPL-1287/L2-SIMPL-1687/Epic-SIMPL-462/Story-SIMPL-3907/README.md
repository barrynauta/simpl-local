<!--
key: SIMPL-3907
type: Story
summary: "[UI] Verify secure connection to Dataspace Governance Authority - user without specific role"
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-462]
created: 2024-08-26
updated: 2026-12-01
-->

# SIMPL-3907 - [UI] Verify secure connection to Dataspace Governance Authority - user without specific role

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1687](../../README.md) (L2) › [SIMPL-462](../README.md) (Epic) › SIMPL-3907 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an onboarded participant with another role than the *Tier 2 setup administration* role, navigating to the "/echo" service

**I want to**

see my credentials information and the connection status information

**So that**

I can ensure that the security is provided by mTLS connection and hence my connection to the dataspace governance authority is secure.

**Acceptance Criteria**:

1. **Given that I am an onboarded participant user without a specific role and that I am navigating to the "/echo" service, then I should see an indicator showing that the connection to the dataspace governance authority is secured by an mTLS connection**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-462 - Tier2 credential status page](../README.md) (Epic)

