<!--
key: SIMPL-20560
type: Story
summary: "[API] Participant processes a role request of an end user during review"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-6323]
created: 2025-11-11
updated: 2026-12-01
-->

# SIMPL-20560 - [API] Participant processes a role request of an end user during review

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19793](../../README.md) (L2) › [SIMPL-6323](../README.md) (Epic) › SIMPL-20560 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

via an API, mark as reviewed the role request and, if approved, assign the roles to the user

**So that**

the user can use Simpl-Open functionalities according to the roles they have been assigned

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** the status of the role request is OPEN\
    **AND** the request body contains\
        status (string | enum) - status of the role request\
        rolesAssigned (array | string) - list of assigned roles\
    **AND** the status element in the request body is APPROVED\
    **AND** the rolesAssigned element in the request body contains at least one role\
    **AND** all roles in the rolesAssigned element in the request body are valid\
    **THEN** I receive a 204 No Content response\
    **AND** the system adds the roles specified in the rolesAssigned element of the request body to the user
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** the status of the role request is OPEN\
    **AND** the request body contains\
        status (string | enum) - status of the role request\
        rolesAssigned (array | string) - list of assigned roles\
    **AND** the status element in the request body is APPROVED\
    **AND** the rolesAssigned element in the request body contains one or more invalid roles\
    **THEN** I receive a 400 Bad Request
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** the status of the role request is OPEN\
    **AND** the request body contains\
        status (string | enum) - status of the role request\
        rolesAssigned (array | string) - list of assigned roles\
    **AND** the status element in the request body is OPEN\
    **AND** the rolesAssigned element in the request body contains at least one valid role\
    **THEN** I receive a 400 Bad Request
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** the status of the role request is OPEN\
    **AND** the request body contains\
        status (string | enum) - status of the role request\
        rolesAssigned (array | string) - list of assigned roles\
    **AND** the status element in the request body is REJECTED\
    **THEN** I receive a 204 No Content response\
    **AND** the system does not change the set of roles already assigned to the user (if it exists)
5. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roleRequests/{roleRequestId}\
    **AND** the API request is malformed\
    **THEN** I receive a 400 Bad Request
6. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is not a existing role request in the system\
    **THEN** I receive a 404 NOT FOUND
7. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roleRequests/{requestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** the status of the role request is not OPEN\
    **THEN** I receive a 409 Conflict
8. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a PUT /tier1/v2/roleRequests/{roleRequestId}\
    **THEN** I receive a 401 Unauthorized response
9. **GIVEN** I am an authenticated user without T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roleRequests/{roleRequestId}\
    **THEN** I receive a 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6323 - Dataspace Participant - Handling end user's role requests](../README.md) (Epic)

