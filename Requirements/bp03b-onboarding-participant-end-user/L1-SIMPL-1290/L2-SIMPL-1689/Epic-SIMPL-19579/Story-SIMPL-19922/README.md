<!--
key: SIMPL-19922
type: Story
summary: "[API] Participant changes the user status"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-19579]
created: 2025-10-24
updated: 2026-12-01
-->

# SIMPL-19922 - [API] Participant changes the user status

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-19922 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This User Story is related to API defined in the API Definition task SIMPL-20598*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

via an API, disable or enable a user, by updating its status

**So that**

I can control if they can or not perform operations in the Participant's Agent

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId}\
    **AND** userId is a valid identifier of an existing user in the system\
    **AND** the request body contains in the element enabled a boolean value\
    **THEN** the status of the user is updated accordingly to the input parameter\
    **AND** I receive a 204 No Content response
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId}\
    **AND** userId is not a valid identifier of a user existing in the system\
    **THEN** I receive a 404 NOT FOUND
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId}\
    **AND** the request is malformed\
    **THEN** I receive a 400 Bad Request
4. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a PUT /tier1/v2/users/{userId}\
    **THEN** I receive a 401 Unauthorized response
5. **GIVEN** I am an authenticated without T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId}\
    **THEN** I receive a 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

