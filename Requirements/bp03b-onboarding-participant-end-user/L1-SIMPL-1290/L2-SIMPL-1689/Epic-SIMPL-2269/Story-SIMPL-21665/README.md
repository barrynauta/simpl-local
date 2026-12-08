<!--
key: SIMPL-21665
type: Story
summary: "[API] [IMPROVEMENT] Default role assigned with approval of role requests in the Participant's Agent"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2269]
created: 2025-12-02
updated: 2026-12-01
-->

# SIMPL-21665 - [API] [IMPROVEMENT] Default role assigned with approval of role requests in the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-2269](../README.md) (Epic) › SIMPL-21665 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is part of a set of user stories related to an enhancement to the Users and Roles module which involves the default assignment of a generic SIMPL_USER role to any local end user of the Participant Agent.*

*This role is crucial for improving RBAC policies, enabling Simpl-Open to distinguish between local and federated end users. A local end user will always possess at least the default SIMPL_USER role, while a federated end user will not.*

*This distinction, enforced via RBAC policies, allows the system to restrict specific resources (APIs or UI pages) only to local end users. Federated end users will be denied access until they are formally onboarded and assigned at least the SIMPL_USER role.*

*Reference for terms Federated End User and Local End User: \[REDACTED\]*

*This User Story focuses on the improvement of the API for reviewing of a role request (PUT /tier1/v2/roleRequest/{roleRequestId}) for an end user, covered by SIMPL-20560*

*When reviewing a role request submitted by an end user without the SIMPL_USER role (a federated end user), the SIMPL_USER role must be contained in the roles to assign list of the API request. If the role request is submitted by an end user with the role SIMPL_USER already assigned, the API will follow the behaviour defined in the original user story.*

*API Definition task SIMPL-20598*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

have the default SIMPL_USER role assigned to federated end users requesting for roles

**So that**

I can ensure access to specific resources available only for local end users

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roleRequest/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** the status of the role request is OPEN\
    **AND** the request body contains\
        status (string | enum) - status of the role request\
        rolesAssigned (array | string) - list of assigned roles\
    **AND** the status element in the request body is APPROVED\
    **AND** the role SIMPL_USER is not yet assigned to the end user\
    **AND** the rolesAssigned element in the request body contains at least one role\
    **AND** it contains at least the SIMPL_USER role\
    **AND** all roles in the rolesAssigned element in the request body are valid\
    **THEN** I receive a 204 No Content response\
    **AND** the system adds the roles specified in the rolesAssigned element of the request body to the user
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/roleRequest/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** the status of the role request is OPEN\
    **AND** the request body contains\
        status (string | enum) - status of the role request\
        rolesAssigned (array | string) - list of assigned roles\
    **AND** the status element in the request body is APPROVED\
    **AND** the role SIMPL_USER is not yet assigned to the end user\
    **AND** the rolesAssigned element in the request body contains at least one role\
    **AND** it \*\* doesn't contain at least the SIMPL_USER role\
    **THEN** I receive a 400 Bad Request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2269 - Dataspace Participant - assigning roles to end users](../README.md) (Epic)

