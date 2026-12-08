<!--
key: SIMPL-20562
type: Story
summary: "[API] Participant retrieves the list of role requests submitted by the end user"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-6274]
created: 2025-11-11
updated: 2026-12-01
-->

# SIMPL-20562 - [API] Participant retrieves the list of role requests submitted by the end user

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-20562 (Story)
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

via an API, retrieve a paginated and filterable list of the role requests I submitted

**So that**

I can view any role request that I submitted

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a GET /tier1/v2/user/roleRequests request with optional filters \
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of my submitted role requests with:\
      id (UUID) - role request unique identifier in the participant's agent,\
          createdBy (string) - email of the creator of the role request\
          reviewedBy (string) - email of the reviewer of the role request \
          status (string | enum) - status of the role request\
          rolesRequested (array | string) - list of requested roles\
          rolesAssigned (array | string) - list of assigned roles\
          creationTimestamp (string | timestamp) - timestamp of the role request's creation\
          lastUpdateTimestamp (string | timestamp) - timestamp of the role request's last update\
    **AND** pagination metadata: page, pageSize, total, and navigation URIs (first, last, prev, next)
2. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a GET /tier1/v2/user/roleRequests\
    **AND** I specified a search filter (status)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of roles that match the filter criteria
3. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a GET /tier1/v2/user/roleRequests\
    **AND** I specified a search filter (status)\
    **AND** the filter does not match any role\
    **THEN** I receive a 200 OK response\
    **AND** I receive an empty paginated list
4. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a GET /tier1/v2/user/roleRequests\
    **AND** I specified creation timestamp descending/ascending as sorting parameter\
    **THEN** I receive a paginated list of roles sorted by creation timestamp descending/ascending
5. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a GET /tier1/v2/user/roleRequests\
    **AND** the API request is malformed\
    **THEN** I receive a 400 Bad Request
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /tier1/v2/user/roleRequests\
    **THEN** I receive a 401 Unauthorized response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

