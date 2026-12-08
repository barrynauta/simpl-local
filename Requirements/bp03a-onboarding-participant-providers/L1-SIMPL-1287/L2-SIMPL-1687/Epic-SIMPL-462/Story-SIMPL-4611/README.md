<!--
key: SIMPL-4611
type: Story
summary: "[UI] [IMPROVEMENT] Verify secure connection to Dataspace Governance Authority - Tier1 information shows the users identity attributes"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-462]
created: 2024-09-12
updated: 2026-12-01
-->

# SIMPL-4611 - [UI] [IMPROVEMENT] Verify secure connection to Dataspace Governance Authority - Tier1 information shows the users identity attributes

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1687](../../README.md) (L2) › [SIMPL-462](../README.md) (Epic) › SIMPL-4611 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves the scenario of the echo service, showing in the Tier1 information also the assigned identity attributes to the end user. Related to SIMPL-479*

**As A**

user of an onboarded participant without any specific role, navigating on the "/echo" service.

**I want to**

see that my connection to the dataspace governance authority is secure

**So that**

the output displays my session information and the credentials information installed inside my agent and connection status information, ensuring that the security is provided by mTLS connection.

**Acceptance Criteria:**

1. **Given that I am an onboarded participant user without a specific role, navigating to the "/echo" service, then I should see an indicator showing that the connection to the dataspace governance authority is secured by an mTLS connection.**
2. **Given that I am an onboarded participant user without a specific role, navigating to the "/echo" service, then I should see the session information displayed, including my username, email, and participant type.**
3. **Given that I am an onboarded participant user without a specific role, navigating to the "/echo" service, then I should see the assigned identity attributes (in addition to username, email, and participant type) displayed in the Tier1 information.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-462 - Tier2 credential status page](../README.md) (Epic)

