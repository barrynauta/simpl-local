<!--
key: SIMPL-19895
type: Story
summary: "[API] [IMPROVEMENT] Participant deletes a role of the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-19575]
created: 2025-10-23
updated: 2026-12-01
-->

# SIMPL-19895 - [API] [IMPROVEMENT] Participant deletes a role of the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-19895 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement on the development covered by user story SIMPL-3991*

*The improvement consists of implementing the v2 endpoint for this functionality. API Definition task: SIMPL-19005*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

via an API, delete a role in my participant's Agent

**So that**

the role cannot be assigned to any user anymore

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a DELETE /tier1/v2/roles/{roleId}\
    **AND** roleId is a valid identifier of a role\
    **AND** matches a non-built-in role in the system\
    **AND** the specified role is not assigned to any user in the Participant\
    **THEN** I receive a 204 No Content response\
    **AND** the role is deleted from the system
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a DELETE /tier1/v2/roles/{roleId}\
    **AND** roleId is a valid identifier of a role\
    **AND** matches a non-built-in role in the system\
    **AND** the specified role is assigned to at least one user in the Participant\
    **THEN** I receive a 409 Conflict response\
    **AND** the role is not deleted from the system
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a DELETE /tier1/v2/roles/{roleId}\
    **AND** roleId is a valid identifier of a role\
    **AND** matches a built-in role in the system\
    **THEN** I receive a 409 Conflict response\
    **AND** the role is not deleted from the system
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a DELETE /tier1/v2/roles/{roleId}\
    **AND** roleId is a valid identifier of a role\
    **AND** does not match any role\
    **THEN** I receive a 404 NOT FOUND response
5. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a DELETE /tier1/v2/roles/{roleId}\
    **AND** the request is invalid\
    **THEN** I receive a 400 Bad Request response
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a DELETE /tier1/v2/roles/{roleId}\
    **THEN** I receive a 401 Unauthorized response
7. **GIVEN** I am an authenticated without T1UAR_M role\
    **WHEN** I send a DELETE /tier1/v2/roles/{roleId}\
    **THEN** I receive a 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

