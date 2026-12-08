<!--
key: SIMPL-3991
type: Story
summary: Management API for Tier1 roles
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19575]
created: 2024-08-27
updated: 2026-12-01
-->

# SIMPL-3991 - Management API for Tier1 roles

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-3991 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role

**I want to**

via an API, manage the Tier1 roles through a CRUD interface (CRUD Interface - SIMPL - Confluence (t-systems.net))

**So that**

I can ensure that the list of roles is and remains aligned with my organisation's needs

**Acceptance Criteria:**

- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for reading a Tier1 role by ID is available, when the user sends a GET request to /role/{id} with the required parameter, then the response status code is 200 OK, and the response body contains the requested Tier1 role's details.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for reading a Tier1 role by ID is available, when the user sends a GET request to /role/{id} with the required parameter and no results is found then the response status code is 404 Not Found.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for updating a Tier1 role is available, when the user sends a PUT request to /role/{id} with the required parameters, then the response status code is 200 OK, and the response body contains the updated Tier1 role's details.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for deleting a Tier1 role is available, when the user sends a DELETE request to /role/{id} with the required parameter, then the response status code is 204 No Content.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for creating a Tier1 role is available, when the user sends a POST request to /role with the required parameters, then the response status code is 201 Created, and the response body contains the newly created Tier1 role's details.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for searching Tier1 roles is available, when the user sends a GET request to /role/search with the required parameters, then the response status code is 200 OK, and the response body contains a list of Tier1 roles matching the search criteria.**
- **Given that the user is logged in without the T1UAR_M role, and the CRUD operations APIs are available, when a user inquiries any of the operations then the response code is 401 Unauthorized.**
- **Given that the user is not logged in, and the CRUD operations APIs are available, when a user inquiries any of the operations then the response code is 401 Unauthorized.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

