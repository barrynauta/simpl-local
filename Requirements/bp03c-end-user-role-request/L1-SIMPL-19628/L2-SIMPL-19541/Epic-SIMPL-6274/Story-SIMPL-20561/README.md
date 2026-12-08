<!--
key: SIMPL-20561
type: Story
summary: "[API] Participant end user creates a role request"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-6274]
created: 2025-11-11
updated: 2026-12-01
-->

# SIMPL-20561 - [API] Participant end user creates a role request

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-20561 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This User Story is related to API defined in the API Definition task SIMPL-20598*

---

**As an**

authenticated user, with or without a role

**I want to**

via an API, create a new role request in my participant's Agent

**So that**

if approved, I can use Simpl-Open functionalities according to the roles assigned to my user

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a POST /tier1/v2/roleRequests request\
    **AND** the request body contains:\
       rolesRequested (array | string) - list of requested roles\
    **THEN** the system creates the role request based on the information provided in the request body\
    **AND** the API returns HTTP 201 Created\
    **AND** the response is containing:\
    id (UUID) - role request unique identifier in the participant's agent,\
    createdBy (string) - email of the creator of the role request\
    status (string | enum) - status of the role request\
    rolesRequested (array | string) - list of requested roles\
    creationTimestamp (string | timestamp) - timestamp of the role request's creation\
    lastUpdateTimestamp (string | timestamp) - timestamp of the role request's last update
2. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a POST /tier1/v2/roleRequests request\
    **AND** the API request is malformed\
    **THEN** the API returns HTTP 400 Bad Request
3. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a POST /tier1/v2/roleRequests request\
    **AND** one or more roles specified in the payload are already assigned to the target user\
    **THEN** the API returns HTTP 409 Conflict
4. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a POST /tier1/v2/roleRequests request\
    **AND** one or more roles specified in the payload do not exist in the system\
    **THEN** the API returns HTTP 400 Bad Request
5. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a POST /tier1/v2/roleRequests request\
    **AND** one or more roles specified in the payload are already requested with another role request\
    **THEN** the API returns HTTP 422 Unprocessable Entity
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a POST /tier1/v2/roleRequests\
    **THEN** I receive a 401 Unauthorized response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

