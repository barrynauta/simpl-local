<!--
key: SIMPL-722
type: Story
summary: API to remove identity attributes assignment to local roles
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-19583]
created: 2024-06-03
updated: 2026-12-01
-->

# SIMPL-722 - API to remove identity attributes assignment to local roles

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19583](../README.md) (Epic) › SIMPL-722 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant

**I want to**

via an API, delete in my participant agent an Identity Attribute Entity (Identity Attribute - SIMPL - Confluence (t-systems.net)) assignment to the local role

**So that**

I can remove from that local role the authorisation to access/use some functionality/component

**Acceptance Criteria:**

- **Given that the user is logged in with the T1UAR_M role in the Dataspace Governance Authority, when the user sends a DELETE request to the API to remove an Identity Attribute assignment to a local role, then the system returns a successful response code (e.g. 200 OK).**
- **Given that the user is logged in with the T1UAR_M role in the Dataspace Governance Authority, when the user sends a DELETE request to the API to remove an Identity Attribute assignment to a local role, then the system removes the assignment of the Identity Attribute to the local role.**
- **Given that the user is logged in with the T1UAR_M role in the Dataspace Governance Authority, when the user sends a DELETE request to the API to remove an Identity Attribute assignment to a local role, then the system does not return any errors or exceptions.**
- **Given that the user is logged in with the T1UAR_M role in the Dataspace Governance Authority, when the user sends a DELETE request to the API to remove an Identity Attribute assignment to a local role, then the system does not assign the Identity Attribute to the local role anymore.**
- **Given that the user is logged in with the T1UAR_M role in the Dataspace Governance Authority, when the user verifies the assignment of the Identity Attribute to the local role after sending the DELETE request, then the system does not show the Identity Attribute as assigned to the local role.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles](../README.md) (Epic)

