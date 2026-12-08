<!--
key: SIMPL-5115
type: Story
summary: "[API] Management API for mime types"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2175]
created: 2024-09-23
updated: 2026-12-01
-->

# SIMPL-5115 - [API] Management API for mime types

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-3995](../../README.md) (L2) › [SIMPL-2175](../README.md) (Epic) › SIMPL-5115 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier 2 authorization manager* role in the Dataspace Governance Authority

**I want to**

via an API, use a CRUD interface (CRUD Interface - SIMPL - Confluence (t-systems.net)) for the mime types needed in the definition of the onboarding procedure template (Onboarding procedure template - SIMPL - Confluence (t-systems.net)).

**So that**

I can manage the mime types definition

**Acceptance Criteria:**

1. **Given that the user is logged in with the T2IAA_M role, and the API endpoint for reading a mime type by its description is available, when the user sends a GET request to /mime-type/{id} with the required parameter, then the response status code is 200 OK, and the response body contains the requested mime type's details.**
2. **Given that the user is logged in with the T2IAA_M role, and the API endpoint for updating a mime type is available, when the user sends a PUT request to /mime-type/{id} with the required parameters, then the response status code is 200 OK, and the response body contains the updated mime type's details.**
3. **Given that the user is logged in with the T2IAA_M role, and the API endpoint for deleting a mime type is available, when the user sends a DELETE request to /mime-type/{id} with the required parameter, then the response status code is 204 No Content, and the mime type is removed.**
4. **Given that the user is logged in with the T2IAA_M role, and the API endpoint for creating a mime type is available, when the user sends a POST request to /mime-type with the required parameters, then the response status code is 201 Created, and the response body contains the newly created mime type's details.**
5. **Given that the user is logged in with the T2IAA_M role, and the API endpoint for retrieving all mime types is available, when the user sends a GET request to /mime-type, then the response status code is 200 OK, and the response body contains a list of all mime types.**
6. **Given that the user is logged in without the T2IAA_M role, and the API endpoint is available, when the user sends a request (GET, POST, PUT, or DELETE) to any of the /mime-type endpoints, then the response status code is 403 Forbidden, and the response body contains an error message indicating insufficient permissions.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2175 - Onboarding Process Governance Framework - resources/documents](../README.md) (Epic)

