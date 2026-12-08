<!--
key: SIMPL-19915
type: Story
summary: "[API] [IMPROVEMENT] Participant retrieves the list of Participant's Agent users"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-19579]
created: 2025-10-24
updated: 2026-12-01
-->

# SIMPL-19915 - [API] [IMPROVEMENT] Participant retrieves the list of Participant's Agent users

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-19915 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement on the development covered by user story SIMPL-3992*

*The improvement consists of implementing the v2 endpoint for this functionality. API Definition task: SIMPL-19005*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

via an API, retrieve a paginated and filterable list of the users defined in my participant's Agent

**So that**

I can view any users's information

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users request with optional filters \
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of users with:\
    id (UUID) - user unique identifier in the participant's agent,\
    username (string) - unique username of the user,\
    firstName (string) - firstname of the user\
    lastName (string) - lastname of the user\
    roles (array) - list of roles assigned to the user\
    email (string) - email of the user\
    enabled (boolean) - boolean representing the status of the user\
    *federated - flag stating if the user is a federated user \**\
    **AND** pagination metadata: page, pageSize, total, and navigation URIs (first, last, prev, next)
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users\
    **AND** I specified a search filter (username, firstname, lastname, email, enabled)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of users that match the filter criteria
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users\
    **AND** I specified a search filter (username, firstname, lastname, email, enabled)\
    **AND** the filter does not match any role\
    **THEN** I receive a 200 OK response\
    **AND** I receive an empty paginated list
4. **AC REMOVED.** See comment below.
5. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** the API request is malformed\
    **WHEN** I send a GET /tier1/v2/users\
    **THEN** I receive a 400 Bad Request
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /tier1/v2/users\
    **THEN** I receive a 401 Unauthorized response
7. **GIVEN** I am an authenticated without T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users\
    **THEN** I receive a 403 Forbidden response

*\* The implementation of the federated feature has been postponed and will be managed in a dedicated user story.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

