<!--
key: SIMPL-21661
type: Story
summary: "[API] [IMPROVEMENT] Enforce SIMPL_USER role in new role request in the Participant's Agent"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2269]
created: 2025-12-02
updated: 2026-12-01
-->

# SIMPL-21661 - [API] [IMPROVEMENT] Enforce SIMPL_USER role in new role request in the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-2269](../README.md) (Epic) › SIMPL-21661 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is part of a set of user stories related to an enhancement to the Users and Roles module which involves the default assignment of a generic SIMPL_USER role to any local end user of the Participant Agent.*

*This role is crucial for improving RBAC policies, enabling Simpl-Open to distinguish between local and federated end users. A local end user will always possess at least the default SIMPL_USER role, while a federated end user will not.*

*This distinction, enforced via RBAC policies, allows the system to restrict specific resources (APIs or UI pages) only to local end users. Federated end users will be denied access until they are formally onboarded and assigned at least the SIMPL_USER role.*

*Reference for terms Federated End User and Local End User: \[REDACTED\]*

*This User Story focuses on the improvement during the creation of a role request for an end user, covered by SIMPL-20561. When a role request is created by an end user who does not yet have the SIMPL_USER role assigned, and there isn't a previously submitted role request currently in status OPEN that includes that role, the role request must include the SIMPL_USER role. This scenario will typically occur when a federated end user is initiating their first role request within the Participant Agent.*

*API Definition task: SIMPL-20598*

---

**As an**

authenticated user, without the SIMPL_USER default role

**I want to**

ensure that the SIMPL_USER role is being assigned to me, when doing my first Role Request

**So that**

if the role request is approved, I can access to specific resources available only for local end users

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user without SIMPL_USER role assigned\
    **WHEN** I send a POST /tier1/v2/roleRequests request\
    **AND** the request body contains:\
       rolesRequested (array | string) - list of requested roles\
    **AND** the rolesRequested list contains at least SIMPL_USER role\
    **AND** the SIMPL_USER role is not already requested with another role request currently in status OPEN \
    **THEN** the system creates the role request based on the information provided in the request body\
    **AND** the API returns HTTP 201 Created\
    **AND** the response is containing:\
    id (UUID) - role request unique identifier in the participant's agent,\
    createdBy (string) - email of the creator of the role request\
    status (string | enum) - status of the role request\
    rolesRequested (array | string) - list of requested roles\
    creationTimestamp (string | timestamp) - timestamp of the role request's creation\
    lastUpdateTimestamp (string | timestamp) - timestamp of the role request's last update
2. **GIVEN** I am an authenticated user without SIMPL_USER role assigned\
    **WHEN** I send a POST /tier1/v2/roleRequests request\
    **AND** the request body contains:\
       rolesRequested (array | string) - list of requested roles\
    **AND** the rolesRequested list doesn't contain at least SIMPL_USER role\
    **AND** the SIMPL_USER role is already requested with another role request currently in status OPEN \
    **THEN** the system creates the role request based on the information provided in the request body\
    **AND** the API returns HTTP 201 Created\
    **AND** the response is containing:\
    id (UUID) - role request unique identifier in the participant's agent,\
    createdBy (string) - email of the creator of the role request\
    status (string | enum) - status of the role request\
    rolesRequested (array | string) - list of requested roles\
    creationTimestamp (string | timestamp) - timestamp of the role request's creation\
    lastUpdateTimestamp (string | timestamp) - timestamp of the role request's last update
3. **GIVEN** I am an authenticated user without SIMPL_USER role assigned\
    **WHEN** I send a POST /tier1/v2/roleRequests request\
    **AND** the request body contains:\
       rolesRequested (array | string) - list of requested roles\
    **AND** the rolesRequested list doesn't contain at least SIMPL_USER role\
    **AND** the SIMPL_USER role is not already requested with another role request currently in status OPEN\
    **THEN** the API returns HTTP 400 Bad Request\
    **AND** the role request is not created

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2269 - Dataspace Participant - assigning roles to end users](../README.md) (Epic)

