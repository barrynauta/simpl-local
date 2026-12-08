<!--
key: SIMPL-19921
type: Story
summary: "[API] Participant updates the list of roles assigned to a user"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
components: [IAA]
parents: [SIMPL-2269]
created: 2025-10-24
updated: 2026-12-01
-->

# SIMPL-19921 - [API] Participant updates the list of roles assigned to a user

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-2269](../README.md) (Epic) › SIMPL-19921 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

via an API, update the list of roles assigned to the user

**So that**

I can change the actions the user can perform

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId}/roles\
    **AND** userId is a valid identifier of a user existing in the system\
    **AND** the request body contains a list of role ids, the unique identifiers of the roles\
    **THEN** the system updates the roles assigned to the user\
    **AND** I receive a 204 No Content response
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId}/roles\
    **AND** userId is not a valid identifier of a user existing in the system\
    **THEN** I receive a 404 NOT FOUND
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId}/roles\
    **AND** the API request is malformed\
    **THEN** I receive a 400 Bad Request
4. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a PUT /tier1/v2/users/{userId}/roles\
    **THEN** I receive a 401 Unauthorized response
5. **GIVEN** I am an authenticated without T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId}/roles\
    **THEN** I receive a 403 Forbidden response
6. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId}/roles\
    **AND** the request contains one or more disabled roles\
    **THEN** I receive a 409 Conflict
7. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId}/roles\
    **AND** the request contains one or more roles that don't exist in Simpl-Open\
    **THEN** I receive a 404 Not Found

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2269 - Dataspace Participant - assigning roles to end users](../README.md) (Epic)

