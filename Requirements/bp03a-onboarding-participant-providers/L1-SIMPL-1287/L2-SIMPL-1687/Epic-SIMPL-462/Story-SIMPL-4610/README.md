<!--
key: SIMPL-4610
type: Story
summary: "[UI] [IMPROVEMENT] Verify secure connection to Dataspace Governance Authority - authority is down"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-462]
created: 2024-09-12
updated: 2026-12-01
-->

# SIMPL-4610 - [UI] [IMPROVEMENT] Verify secure connection to Dataspace Governance Authority - authority is down

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1687](../../README.md) (L2) › [SIMPL-462](../README.md) (Epic) › SIMPL-4610 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves the scenario of the echo service used during a downtime operation of the Dataspace Governance Authority. Related to SIMPL-479*

**As A**

user of an onboarded participant without any specific role, navigating on the "/echo" service during a downtime of the Dataspace Governance Authority

**I want to**

see the tier1 information and an error message on the temporary unavailability of the Dataspace Governance Authority

**So that**

I'm aware of the issues on the Dataspace Governance Authority

**Acceptance Criteria:**

1. **Given that I am an onboarded participant user without a specific role, navigating to the "/echo" service, and the Dataspace Governance Authority is temporarily down,**\
    **then I should see an error message indicating that the Dataspace Governance Authority is temporarily unavailable.**
2. **Given that I am an onboarded participant user without a specific role, navigating to the "/echo" service, and the Dataspace Governance Authority is temporarily down,**\
    **then I should see tier1 information (e.g. username, email) displayed, but without credential details and identity attributes.**
3. **Given that I am an onboarded participant user without a specific role, navigating to the "/echo" service, and the Dataspace Governance Authority is temporarily down,**\
    **then the error message should explicitly mention that the Dataspace Governance Authority is experiencing temporary downtime and that the connection cannot be established.**
4. **Given that I am an onboarded participant user without a specific role, navigating to the "/echo" service, and the Dataspace Governance Authority is temporarily down,**\
    **then the error message should provide a clear indication that the connection to the Dataspace Governance Authority is not secure, due to the authority being down.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-462 - Tier2 credential status page](../README.md) (Epic)

