<!--
key: SIMPL-21663
type: Story
summary: "[API] [IMPROVEMENT] Default role assigned on updating existing end users in the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19579]
created: 2025-12-02
updated: 2026-12-01
-->

# SIMPL-21663 - [API] [IMPROVEMENT] Default role assigned on updating existing end users in the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-21663 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is part of a set of user stories related to an enhancement to the Users and Roles module which involves the default assignment of a generic SIMPL_USER role to any local end user of the Participant Agent.*

*This role is crucial for improving RBAC policies, enabling Simpl-Open to distinguish between local and federated end users. A local end user will always possess at least the default SIMPL_USER role, while a federated end user will not.*

*This distinction, enforced via RBAC policies, allows the system to restrict specific resources (APIs or UI pages) only to local end users. Federated end users will be denied access until they are formally onboarded and assigned at least the SIMPL_USER role.*

*Reference for terms Federated End User and Local End User: \[REDACTED\]*

*This User Story focuses on the improvement during updating an existing user, covered by SIMPL-19918*

*When updating an end user, the role SIMPL_USER must be in the role list*

*API Definition task: SIMPL-19005*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

ensure that, when updating an end user, the SIMPL_USER role is and remains assigned to that end user

**So that**

I can enhance RBAC policies to allow specific resources only to local end users

**Acceptance Criteria:**

1. \[Deprecates AC1 of SIMPL19918\]\
    **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId}\
    **AND** userId is a valid user in the system\
    **AND** the request body contains:\
    username (string) - unique username of the user,\
    firstName (string) - firstname of the user\
    lastName (string) - lastname of the user\
    roles (array) - list of roles assigned to the user\
    email (string) - email of the user\
    status (string) - status of the user, enabled/disabled\
    **AND** the list of roles in the API request contains at least the SIMPL_USER role\
    **THEN** the system updates the user according to the input parameters\
    **AND** I receive a 204 No Content response
2. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **WHEN** I send a PUT /tier1/v2/users/{userId} API request to update an existing user\
    **AND** the list of roles in the API request doesn't contain at least the SIMPL_USER role\
    **THEN** the API returns HTTP 400 Bad Request\
    **AND** the user is not updated

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

