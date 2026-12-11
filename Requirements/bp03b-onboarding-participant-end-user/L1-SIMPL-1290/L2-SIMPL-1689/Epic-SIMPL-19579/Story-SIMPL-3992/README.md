<!--
key: SIMPL-3992
type: Story
summary: Management API for Agent Users
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19579]
created: 2024-08-27
updated: 2026-12-01
-->

# SIMPL-3992 - Management API for Agent Users

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-3992 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role

**I want to**

via an API, manage the agent users through a CRUD interface (CRUD Interface - SIMPL - Confluence (t-systems.net))

**So that**

I can ensure that the list of users allowed to access the Simpl-Open agent is up-to-date

\*Keycloak user's Username cannot be updated once created (i.e. cannot be included in the PUT request)

**Acceptance Criteria:**

- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for reading an end user by ID is available, when the user sends a GET request to /user/{id} with the required parameter, then the response status code is 200 OK, and the response body contains the requested end user's details.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for reading a Tier1 user by ID is available, when the user sends a GET request to /user/{id} with the required parameter and no results is found then the response status code is 404 Not Found.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for updating an end user is available, when the user sends a PUT request to /user/{id} with the required parameters, then the response status code is 200 OK, and the response body contains the updated Tier1 end user's details.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for deleting an end user is available, when the user sends a DELETE request to /end-user/{id} with the required parameter, then the response status code is 204 No Content.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for creating an end user is available, when the user sends a POST request to /user with the required parameters, then the response status code is 201 Created, and the response body contains the newly created end user's details.**
- **Given that the user is logged in without the T1UAR_M role, and the CRUD operations APIs are available, when a user inquiries any of the operations then the response code is 401 Unauthorized.**
- **Given that the user is not logged in, and the CRUD operations APIs are available, when a user inquiries any of the operations then the response code is 401 Unauthorized.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

