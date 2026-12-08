<!--
key: SIMPL-721
type: Story
summary: API to copy Identity Attributes assigned to a local role to another local role
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-19583]
created: 2024-06-03
updated: 2026-12-01
-->

# SIMPL-721 - API to copy Identity Attributes assigned to a local role to another local role

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19583](../README.md) (Epic) › SIMPL-721 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant

**I want to**

via an API, copy the complete list of Identity Attributes (Identity Attribute - SIMPL - Confluence (t-systems.net)) for a specific local role to another role

**So that**

I can assign the same Identity Attributes to that local role

**Acceptance Criteria**:

1. **Given that the user is logged in with the T1UAR_M role in the Dataspace Governance Authority, when the user sends a POST request to the API to copy Identity Attributes from a source local role to a target local role, then the system returns a successful response code (e.g. 200 OK).**
2. **Given that the user is logged in with the T1UAR_M role in the Dataspace Governance Authority, when the user sends a POST request to the API to copy Identity Attributes from a source local role to a target local role, then the system copies all Identity Attributes assigned to the source local role to the target local role.**
3. **Given that the user is logged in with the T1UAR_M role in the Dataspace Governance Authority, when the user sends a POST request to the API to copy Identity Attributes from a source local role to a target local role, then the system does not return any errors or exceptions.**
4. **Given that the user is logged in with the T1UAR_M role in the Dataspace Governance Authority, when the user verifies the assignment of Identity Attributes to the target local role after sending the POST request, then the system shows the copied Identity Attributes assigned to the target local role.**
5. **Given that the user is logged in with the T1UAR_M role in the Dataspace Governance Authority, when the user verifies the assignment of Identity Attributes to the source local role after sending the POST request, then the system shows the same assignment of Identity Attributes as before the copy operation.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles](../README.md) (Epic)

