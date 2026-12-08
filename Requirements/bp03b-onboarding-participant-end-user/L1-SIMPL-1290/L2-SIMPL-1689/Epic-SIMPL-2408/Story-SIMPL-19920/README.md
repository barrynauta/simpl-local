<!--
key: SIMPL-19920
type: Story
summary: "[API] [IMPROVEMENT] Participant retrieves the list of roles assigned to the specified user"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
components: [IAA]
parents: [SIMPL-2408]
created: 2025-10-24
updated: 2026-12-01
-->

# SIMPL-19920 - [API] [IMPROVEMENT] Participant retrieves the list of roles assigned to the specified user

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-2408](../README.md) (Epic) › SIMPL-19920 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement on the development covered by user story SIMPL-3993*

*The improvement consists of implementing the v2 endpoint for this functionality. API Definition task: SIMPL-19005*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

via an API, retrieve the list of roles assigned to the user

**So that**

I can check which actions the user can perform

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users/{userId}/roles\
    **AND** userId is a valid identifier of a user existing in the system\
    **THEN** I receive a 200 OK response\
    **AND** the response is containing a list of roles defined as:\
    id - the unique identifier of the role\
    code - the unique code identifying the role\
    *name - human readable name of the role, \**\
    description - the description of the code
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users/{userId}/roles\
    **AND** userId is not an existing user in the system\
    **THEN** I receive a 404 NOT FOUND
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users/{userId}/roles\
    **AND** the API request is malformed\
    **THEN** I receive a 400 Bad Request
4. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /tier1/v2/users/{userId}/roles\
    **THEN** I receive a 401 Unauthorized response
5. **GIVEN** I am an authenticated without T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/users/{userId}/roles\
    **THEN** I receive a 403 Forbidden response

*\* The 'name' element will contain the same value as the 'code' element. The actual implementation will be handled in a dedicated user story.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2408 - Dataspace Participant - Retrieve end user assigned roles and identity attributes](../README.md) (Epic)

