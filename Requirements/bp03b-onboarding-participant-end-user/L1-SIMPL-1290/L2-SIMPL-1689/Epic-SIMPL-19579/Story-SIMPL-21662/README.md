<!--
key: SIMPL-21662
type: Story
summary: "[API] [IMPROVEMENT] Default role assigned to new end users in the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-19579]
created: 2025-12-02
updated: 2026-12-01
-->

# SIMPL-21662 - [API] [IMPROVEMENT] Default role assigned to new end users in the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-21662 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is part of a set of user stories related to an enhancement to the Users and Roles module which involves the default assignment of a generic SIMPL_USER role to any local end user of the Participant Agent.*

*This role is crucial for improving RBAC policies, enabling Simpl-Open to distinguish between local and federated end users. A local end user will always possess at least the default SIMPL_USER role, while a federated end user will not.*

*This distinction, enforced via RBAC policies, allows the system to restrict specific resources (APIs or UI pages) only to local end users. Federated end users will be denied access until they are formally onboarded and assigned at least the SIMPL_USER role.*

*Reference for terms Federated End User and Local End User: \[REDACTED\]*

*This User Story focuses on the improvement during the creation of the user, covered by SIMPL-19916. When an end user is created, the SIMPL_USER role must be assigned.*

*API Definition task: SIMPL-19005*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

ensure that the SIMPL_USER role is being assigned to every new end user in my Participant's Agent

**So that**

I can allow access to specific resources available only for local end users

**Acceptance Criteria:**

1. \[Deprecates AC1 of SIMPL-19916\]\
    **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a POST /tier1/v2/users request\
    **AND** the request body contains:\
    username (string) - unique username of the user,\
    password (string) - password of the user,\
    firstName (string) - firstname of the user\
    lastName (string) - lastname of the user\
    roles (array) - list of roles assigned to the user\
    email (string) - email of the user\
    status (string) - status of the user, enabled/disabled\
    **AND** the list of roles in the API request contains at least the SIMPL_USER role \
    **THEN** the system creates the user based on the input parameters \
    **AND** the API returns HTTP 201 Created\
    **AND** the response is containing:\
    id (UUID) - user unique identifier in the participant's agent,\
    username (string) - unique username of the user,\
    firstName (string) - firstname of the user\
    lastName (string) - lastname of the user\
    roles (array) - list of roles assigned to the user\
    email (string) - email of the user\
    status (string) - status of the user, enabled/disabled\
    *federated - flag stating if the user is a federated user \**
2. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **WHEN** I send a POST /tier1/v2/users API request to create a new user\
    **AND** the list of roles in the API request doesn't contain at least the SIMPL_USER role\
    **THEN** the API returns HTTP 400 Bad Request\
    **AND** the user is not created

*\* The implementation of the federated functionality has been postponed and will be managed in a dedicated user story.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

