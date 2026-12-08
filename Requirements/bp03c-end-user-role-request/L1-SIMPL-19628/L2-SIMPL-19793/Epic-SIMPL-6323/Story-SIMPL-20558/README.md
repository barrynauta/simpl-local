<!--
key: SIMPL-20558
type: Story
summary: "[API] Participant retrieves the list of end users role requests"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-6323]
created: 2025-11-11
updated: 2026-12-01
-->

# SIMPL-20558 - [API] Participant retrieves the list of end users role requests

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19793](../../README.md) (L2) › [SIMPL-6323](../README.md) (Epic) › SIMPL-20558 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

via an API, retrieve a paginated and filterable list of the role request submitted in my participant's Agent

**So that**

I can view any role request information

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roleRequests API request\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of role requests with:\
      id (UUID) - role request unique identifier in the participant's agent,\
          createdBy (string) - email of the creator of the role request\
          reviewedBy (string) - email of the reviewer of the role request \
          status (string | enum) - status of the role request\
          rolesRequested (array | string) - list of requested roles\
          rolesAssigned (array | string) - list of assigned roles\
          creationTimestamp (string | timestamp) - timestamp of the role request creation\
          lastUpdateTimestamp (string | timestamp) - timestamp of the role request last update\
    **AND** pagination metadata: page, pageSize, total, and navigation URIs (first, last, prev, next)
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roleRequests\
    **AND** I specified a search filter (email, status)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of roles that match the filter criteria
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roleRequests\
    **AND** I specified a search filter (email, status)\
    **AND** the filter does not match any role\
    **THEN** I receive a 200 OK response\
    **AND** I receive an empty paginated list
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roleRequests\
    **AND** I specified creation timestamp descending/ascending as sorting parameter\
    **THEN** I receive a paginated list of roles sorted by creation timestamp descending/ascending
5. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roleRequests\
    **AND** the API request is malformed\
    **THEN** I receive a 400 Bad Request
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /tier1/v2/roleRequests\
    **THEN** I receive a 401 Unauthorized response
7. **GIVEN** I am an authenticated without T1UAR_M role\
    **WHEN** I request GET /tier1/v2/roleRequests\
    **THEN** I receive a 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6323 - Dataspace Participant - Handling end user's role requests](../README.md) (Epic)

