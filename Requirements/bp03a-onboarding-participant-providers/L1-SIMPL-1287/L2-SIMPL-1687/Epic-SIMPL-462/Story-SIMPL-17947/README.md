<!--
key: SIMPL-17947
type: Story
summary: "[UI][REFACTOR] Verify secure connection to Dataspace Governance Authority"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-462]
created: 2025-09-08
updated: 2026-12-01
-->

# SIMPL-17947 - [UI][REFACTOR] Verify secure connection to Dataspace Governance Authority

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1687](../../README.md) (L2) › [SIMPL-462](../README.md) (Epic) › SIMPL-17947 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story refactors the API endpoint called by the page functionality using the v2 endpoint. The UI will show the same results for any users in the participant agent.*

**As a**

user of an onboarded participant without any specific role, navigating on the "/echo" service

**I want to**

via a UI, see that my connection to the dataspace governance authority is secure

**So that**

the output displays the credentials information installed inside my agent and connection status information, ensuring that the security is provided by an mTLS connection

**Acceptance Criteria:**

1. **GIVEN** that I am an onboarded participant user without a specific role\
    **WHEN** I navigate to the "/echo" service\
    **THEN** the page should invoke the GET tier1/v2/echo API\
    **AND** I should see an indicator showing that the connection to the dataspace governance authority is secured by an mTLS connection
2. **GIVEN** that I am an onboarded participant user without a specific role\
    **WHEN** I navigate to the "/echo" service\
    **THEN** the page should invoke the GET tier1/v2/echo API\
    **AND** I should see the identity attributes assigned by the dataspace governance authority

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-462 - Tier2 credential status page](../README.md) (Epic)

