<!--
key: SIMPL-21598
type: Story
summary: "[API] [IMPROVEMENT] Participant enables or disables a role"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19575]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21598 - [API] [IMPROVEMENT] Participant enables or disables a role

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-21598 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement on the development covered by user stories SIMPL-19892, SIMPL-19894, SIMPL-19897, SIMPL-19893*

*The improvement consists of implementing the enable/disable functionality.*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

via an API, enable or disable a role

**So that**

the role definitions can be kept aligned with my evolving organisation and security rules

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}\
    **AND** roleId is a valid identifier of an existing role in the system\
    **AND** the request body contains in the element enabled a boolean with value either true or false\
    **THEN** the status of the role is updated accordingly to the input parameter\
    **AND** I receive a 204 No Content response
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a POST /tier1/v2/roles request\
    **AND** the request body contains all information required, including the enabled element with a boolean with value either true or false\
    **THEN** the API returns HTTP 201 Created \
    **AND** the role is created according to the input parameters
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roles request\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of roles with:\
       id (UUID) - role unique identifier in the participant's agent,\
       code (string) - unique code identifying the role,\
       *name (string) - human readable name of the role, \**\
       description (string) - human readable description of the role,\
       *builtIn (boolean) - flag stating if the role is predefined and therefore cannot be created modified or deleted \**\
       enabled (boolean) - flag stating if the role is enabled and therefore can be assigned to users \
    **AND** pagination metadata: page, pageSize, total, and navigation URIs (first, last, prev, next)
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roles/{roleId}\
    **AND** roleId is a valid identifier of a role\
    **AND** matches a role in the system\
    **THEN** I receive a 200 OK response\
    **AND** the response is containing:\
      id (UUID) - role unique identifier in the participant's agent,\
      code (string) - unique code identifying the role,\
      *name (string) - human readable name of the role, \**\
      description (string) - human readable description of the role,\
      *builtIn (boolean) - flag stating if the role is predefined and therefore cannot be created modified or deleted \**\
      enabled (boolean) - flag stating if the role is enabled and therefore can be assigned to users

*\* The implementation of the name and built-in functionalities are addressed with user stories SIMPL-21601 and SIMPL-21605*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

