<!--
key: SIMPL-20559
type: Story
summary: "[API] Participant retrieves a role request of an end user"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-6323]
created: 2025-11-11
updated: 2026-12-01
-->

# SIMPL-20559 - [API] Participant retrieves a role request of an end user

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19793](../../README.md) (L2) › [SIMPL-6323](../README.md) (Epic) › SIMPL-20559 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This endpoint can be used by end users with or without roles. The prerequisite is that the user is authenticated.*

*Users without the T1UAR_M role can only retrieve the role requests they created, whereas users with the T1UAR_M role can view all role requests.*

*The ACs provide a detailed breakdown of the actions that end users can perform according to their current role.*

---

**As an**

authenticated user, with or without a role

**I want to**

via an API, retrieve the information of a role request in my participant's Agent

**So that**

I can view the detailed role request information

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **THEN** I receive a 200 OK response\
    **AND** the response is containing:\
      id (UUID) - role request unique identifier in the participant's agent,\
          createdBy (string) - email of the creator of the role request\
          reviewedBy (string) - email of the reviewer of the role request \
          status (string | enum) - status of the role request\
          rolesRequested (array | string) - list of requested roles\
          rolesAssigned (array | string) - list of assigned roles\
          creationTimestamp (string | timestamp) - timestamp of the role request's creation\
          lastUpdateTimestamp (string | timestamp) - timestamp of the role request's last update
2. **GIVEN** I am an authenticated user without T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** I am the creator of the specified role request\
    **THEN** I receive a 200 OK response\
    **AND** the response is containing:\
      id (UUID) - role request unique identifier in the participant's agent,\
          createdBy (string) - email of the creator of the role request\
          reviewedBy (string) - email of the reviewer of the role request \
          status (string | enum) - status of the role request\
          rolesRequested (array | string) - list of requested roles\
          rolesAssigned (array | string) - list of assigned roles\
          creationTimestamp (string | timestamp) - timestamp of the role request's creation\
          lastUpdateTimestamp (string | timestamp) - timestamp of the role request's last update
3. **GIVEN** I am an authenticated user without T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** I am not the creator of the specified role request\
    **THEN** I receive a 403 Forbidden response
4. **GIVEN** I am an authenticated user with or without a role \
    **WHEN** I send a GET /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is not an existing role request in the system\
    **THEN** I receive a 404 NOT FOUND
5. **GIVEN** I am an authenticated user with or without a role \
    **WHEN** I send a GET /tier1/v2/roleRequests/{roleRequestId}\
    **AND** the API request is malformed\
    **THEN** I receive a 400 Bad Request
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET  /tier1/v2/roleRequests/{roleRequestId}\
    **THEN** I receive a 401 Unauthorized response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6323 - Dataspace Participant - Handling end user's role requests](../README.md) (Epic)

