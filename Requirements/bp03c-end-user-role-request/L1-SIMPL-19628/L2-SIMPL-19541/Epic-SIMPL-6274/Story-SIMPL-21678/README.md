<!--
key: SIMPL-21678
type: Story
summary: "[UI] [IMPROVEMENT] SIMPL_USER role pre-selected in the create role request page in the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-6274]
created: 2025-12-02
updated: 2026-12-01
-->

# SIMPL-21678 - [UI] [IMPROVEMENT] SIMPL_USER role pre-selected in the create role request page in the Participant's Agent

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-21678 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is part of a set of user stories related to an enhancement to the Users and Roles module which involves the default assignment of a generic SIMPL_USER role to any local end user of the Participant Agent.*

*This role is crucial for improving RBAC policies, enabling Simpl-Open to distinguish between local and federated end users. A local end user will always possess at least the default SIMPL_USER role, while a federated end user will not.*

*This distinction, enforced via RBAC policies, allows the system to restrict specific resources (APIs or UI pages) only to local end users. Federated end users will be denied access until they are formally onboarded and assigned at least the SIMPL_USER role.*

*Reference for terms federated end user and local end user: \[REDACTED\]*

*This user story focuses on the improvement during the creation of a role request for an end user, covered by SIMPL-21476. When a federated end user submits their first role request, the UI must preselect SIMPL_USER and not allow it to be unselected from the role selection list.*

---

**As an**

end user without SIMPL_USER role assigned, creating a role request

**I want to**

have the role SIMPL_USER selected and non-removable in the roles selection field during the creation of a role request

**So that**

if the role request is approved, I can ensure that I'm allowed to use specific resources that are available to local end users

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated end user without the SIMPL_USER role\
    **WHEN** I am creating a Role Request\
    **AND** I don't already have an OPEN role request that includes the SIMPL_USER role\
    **THEN** in the role selection input field, the role SIMPL_USER is preselected \
    **AND** the SIMPL_USER role must be non-removable
2. **GIVEN** I am an authenticated end user without the SIMPL_USER role\
    **WHEN** I am creating a Role Request\
    **AND** I already have an OPEN role request that includes the SIMPL_USER role\
    **THEN** in the role selection input field, the role SIMPL_USER is not preselected

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

