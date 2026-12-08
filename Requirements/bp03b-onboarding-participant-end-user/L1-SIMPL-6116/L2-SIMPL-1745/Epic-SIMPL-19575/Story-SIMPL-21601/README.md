<!--
key: SIMPL-21601
type: Story
summary: "[API] [IMPROVEMENT] Participant specifies the role name"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19575]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21601 - [API] [IMPROVEMENT] Participant specifies the role name

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-21601 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement on the development covered by user stories SIMPL-19892, SIMPL-19894, SIMPL-19897, SIMPL-19893*

*The improvement consists of managing the name attribute to specify a human-readable name for the role.*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

via an API, manage the name of the role to specify its human-readable name

**So that**

the roles defined within my Participant Agents will have meaningful, human-readable names to enhance management and clarity

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId} request\
    **AND** roleId is a valid identifier for an existing role in the system\
    **AND** the request body contains all information required, including the name element with a valid string \
    **THEN** the system successfully updates the role, including the name field, according to the input parameters.
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a POST /tier1/v2/roles request\
    **AND** the request body contains all information required including name element\
    **THEN** the API returns HTTP 201 Created \
    **AND** the role is created according to the input parameters
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roles request with optional filters (code, id, name, enabled, predefined)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of roles with:\
       id (UUID) - role unique identifier in the participant's agent,\
       code (string) - unique code identifying the role,\
       name (string) - human readable name of the role, \
       description (string) - human readable description of the role,\
       *builtIn (boolean) - flag stating if the role is predefined and therefore cannot be created modified or deleted \**\
       *enabled (boolean) - flag stating if the role is enabled and therefore can be assigned to users \**\
    **AND** pagination metadata: page, pageSize, total, and navigation URIs (first, last, prev, next)
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roles/{roleId}\
    **AND** roleId is a valid identifier of a role\
    **AND** matches a role in the system\
    **THEN** I receive a 200 OK response\
    **AND** the response is containing:\
      id (UUID) - role unique identifier in the participant's agent,\
      code (string) - unique code identifying the role,\
      name (string) - human readable name of the role, \
      description (string) - human readable description of the role,\
      *builtIn (boolean) - flag stating if the role is predefined and therefore cannot be created modified or deleted \**\
      *enabled (boolean) - flag stating if the role is enabled and therefore can be assigned to users \**

*\* The implementation of enable/disable and built-in functionalities are addressed with user stories SIMPL-21598 and SIMPL-21605*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

