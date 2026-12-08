<!--
key: SIMPL-19917
type: Story
summary: "[API] [IMPROVEMENT] Participant retrieves a user of the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
components: [IAA]
parents: [SIMPL-19579]
created: 2025-10-24
updated: 2026-12-01
-->

# SIMPL-19917 - [API] [IMPROVEMENT] Participant retrieves a user of the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-19917 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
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

via an API, retrieve the information of a user in my participant's Agent

**So that**

I can view the detailed user's information

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users/{userId}\
    **AND** userId is a valid user in the system\
    **THEN** I receive a 200 OK response\
    **AND** the response is containing:\
    id (UUID) - user unique identifier in the participant's agent,\
    username (string) - unique username of the user,\
    firstName (string) - firstname of the user\
    lastName (string) - lastname of the user\
    roles (array) - list of roles assigned to the user\
    email (string) - email of the user\
    enabled (boolean) - boolean representing the status of the user\
    *federated - flag stating if the user is a federated user \**
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users/{userId}\
    **AND** userId is not a existing user in the system\
    **THEN** I receive a 404 NOT FOUND
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users/{userId}\
    **AND** the request is malformed\
    **THEN** I receive a 400 Bad Request
4. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /tier1/v2/users/{userId}\
    **THEN** I receive a 401 Unauthorized response
5. **GIVEN** I am an authenticated without T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users/{userId}\
    **THEN** I receive a 403 Forbidden response

*\* The implementation of the federated functionality has been postponed and will be managed in a dedicated user story.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

