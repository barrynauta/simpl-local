<!--
key: SIMPL-19897
type: Story
summary: "[API] [IMPROVEMENT] Participant updates a role of the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-19575]
created: 2025-10-23
updated: 2026-12-01
-->

# SIMPL-19897 - [API] [IMPROVEMENT] Participant updates a role of the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-19897 (Story)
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

via an API, update a role in my participant's Agent

**So that**

I can change the role information

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}\
    **AND** roleId is a valid identifier of a role\
    **AND** matches a role in the system\
    **AND** the request body contains:\
    code (string) - unique code identifying the role,\
    *name (string) - human readable name of the role, \*\**\
    description (string) - human readable description of the role,\
    *enabled (boolean) - flag stating if the role is enabled and therefore can be assigned to users*\
    **THEN** the system updates the role according to the input parameters\
    **AND** I receive a 204 No Content response
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}\
    **AND** roleId is a valid identifier of a role\
    **AND** does not match any role\
    **THEN** I receive a 404 NOT FOUND
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}\
    **AND** the request is invalid\
    **THEN** I receive a 400 Bad Request
4. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}\
    **THEN** I receive a 401 Unauthorized response
5. **GIVEN** I am an authenticated without T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}\
    **THEN** I receive a 403 Forbidden response

*\* The implementation of the enable/disable functionality has been postponed and will be managed in a dedicated user story.*

*\*\* The 'name' element will contain the same value as the 'code' element. The actual implementation will be handled in a dedicated user story.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

