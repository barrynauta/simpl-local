<!--
key: SIMPL-897
type: Story
summary: Management API for assigning Identity Attributes to onboarded participants
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-10590]
created: 2024-06-17
updated: 2026-12-01
-->

# SIMPL-897 - Management API for assigning Identity Attributes to onboarded participants

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-12197](../../README.md) (L2) › [SIMPL-10590](../README.md) (Epic) › SIMPL-897 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* role in the Dataspace Governance Authority

**I want to**

via an API, use a CRUD interface (CRUD Interface - SIMPL - Confluence (t-systems.net)) for managing the connection between Identity Attributes (Identity Attribute - SIMPL - Confluence (t-systems.net)) and the onboarded participants.

**So that**

I can manage the assignment of identity attributes to participants

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role, and the API endpoint for creating a connection between an Identity Attribute and an onboarded participant is available, when the user sends a PUT request to the API endpoint with the required parameters, then the response status code is 204, and the response body contains the newly created connection details.**
2. **Given that the user is logged in with the IATTR_M role, and the API endpoint for retrieving the Identity Attributes connected to an onboarded participant is available, when the user sends a GET request to the API endpoint with the required parameter, then the response status code is 200, and the response body contains a list of all connected Identity Attributes.**
3. **Given that the user is logged in with the IATTR_M role, and the API endpoint for removing an Identity Attribute connection from an onboarded participant is available, when the user sends a DELETE request to the API endpoint with the required parameters, then the response status code is 204.**\*\*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10590 - Governance Authority assigns identity attributes to participants](../README.md) (Epic)

