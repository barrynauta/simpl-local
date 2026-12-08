<!--
key: SIMPL-19900
type: Story
summary: "[API] [IMPROVEMENT] Participant updates the list of identity attributes assigned to a role"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-19583]
created: 2025-10-23
updated: 2026-12-01
-->

# SIMPL-19900 - [API] [IMPROVEMENT] Participant updates the list of identity attributes assigned to a role

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19583](../README.md) (Epic) › SIMPL-19900 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement on the development covered by user story SIMPL-6763*

*The improvement consists of implementing the v2 endpoint for this functionality. API Definition task: SIMPL-19005*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

via an API, update the list of identity attributes assigned to the role

**So that**

I can change the actions the role can perform within the dataspace

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}/identityAttributes\
    **AND** roleId is a valid identifier of a role\
    **AND** matches a role in the system\
    **AND** the request body contains:\
    code (string) - the unique code identifying the identity attribute\
    **THEN** I receive a 204 No Content response\
    **AND** the system updates the assignment of the specified identity attributes to the role
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}/identityAttributes\
    **AND** roleId is a valid identifier of a role\
    **AND** does not match a role in the system\
    **AND** the parameter does not match any role\
    **THEN** I receive a 404 NOT FOUND
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}/identityAttributes\
    **AND** the request is invalid\
    **THEN** I receive a 400 Bad Request
4. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}/identityAttributes\
    **THEN** I receive a 401 Unauthorized response
5. **GIVEN** I am an authenticated without T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}/identityAttributes\
    **THEN** I receive a 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles](../README.md) (Epic)

