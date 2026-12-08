<!--
key: SIMPL-21605
type: Story
summary: "[API] [IMPROVEMENT] Participant manages built-in roles"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19575]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21605 - [API] [IMPROVEMENT] Participant manages built-in roles

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-21605 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story introduces the attribute built-in in the role entity to identify the predefined set of roles that are available by default after the Agent installation.*

- *The default set of built-in roles is defined here:*\
  \[REDACTED\]
- *Customisation of the built-in roles will be disabled to preserve consistency.*

*This user story is an improvement on the development covered by user stories SIMPL-19892, SIMPL-19894, SIMPL-19897, SIMPL-19893*, SIMPL-19895

---

**As a**

Participant user with the Tier 1 user and role manager role

**I want to**

ensure that built-in roles are correctly defined at setup and immutable at all times

**So that**

consistency of built-in roles is ensured at all times

**Acceptance Criteria**

1. **GIVEN** I am setting up the Participant Agent for the first time\
    **WHEN** I complete the installation process\
    **THEN** the Simpl-Open built-in roles are created within the User and Roles component\
    **AND** the built-in attribute is correctly set to identify these roles.
2. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **WHEN** I send a DELETE /tier1/v2/roles/{roleId} request\
    **AND** roleId identifies a built-in role in the system\
    **THEN** I receive an HTTP 409 Conflict response\
    **AND** the built-in role is not deleted from the system.
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a POST /tier1/v2/roles request\
    **AND** the request body contains the built-in attribute with a true value\
    **THEN** I receive an HTTP 409 Conflict response\
    **AND** the built-in role is not created in the system.
4. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roles/{roleId}\
    **AND** roleId identifies a built-in role in the system\
    **THEN** I receive an HTTP 409 Conflict response\
    **AND** the built-in role is not updated from the system.
5. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roles request\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of roles with:\
       id (UUID) - role unique identifier in the participant's agent,\
       code (string) - unique code identifying the role,\
       *name (string) - human readable name of the role,* \*\
       description (string) - human readable description of the role,\
       builtIn (boolean) - flag stating if the role is predefined and therefore cannot be created modified or deleted \
       *enabled (boolean) - flag stating if the role is enabled and therefore can be assigned to users \**\
    **AND** pagination metadata: page, pageSize, total, and navigation URIs (first, last, prev, next)
6. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roles/{roleId}\
    **AND** roleId is a valid identifier of a role\
    **AND** matches a role in the system\
    **THEN** I receive a 200 OK response\
    **AND** the response is containing:\
      id (UUID) - role unique identifier in the participant's agent,\
      code (string) - unique code identifying the role,\
      *name (string) - human readable name of the role,* \
      description (string) - human readable description of the role,\
      builtIn (boolean) - flag stating if the role is predefined and therefore cannot be created modified or deleted \
      *enabled (boolean) - flag stating if the role is enabled and therefore can be assigned to users \**

*\* The implementation of name and enable/disable functionalities are addressed with user stories SIMPL-21601 and SIMPL-21598*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

