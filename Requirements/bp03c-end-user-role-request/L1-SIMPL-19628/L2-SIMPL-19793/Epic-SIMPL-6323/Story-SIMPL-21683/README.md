<!--
key: SIMPL-21683
type: Story
summary: "[UI] [IMPROVEMENT] SIMPL_USER role pre-selected in the role request review page in the Participant's Agent"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-6323]
created: 2025-12-02
updated: 2026-12-01
-->

# SIMPL-21683 - [UI] [IMPROVEMENT] SIMPL_USER role pre-selected in the role request review page in the Participant's Agent

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19793](../../README.md) (L2) › [SIMPL-6323](../README.md) (Epic) › SIMPL-21683 (Story)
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

*This user story focuses on the improvement during the review of a role request for an end user, covered by* SIMPL-21473.

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

have the role SIMPL_USER selected and non-removable in the roles selection field during a role request review

**So that**

if the role request is approved, I can ensure that end user is allowed to use specific resources that are available to local end users

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I review a role request\
    **AND** SIMPL_USER is not already assigned to the end user \
    **AND** the SIMPL_USER role is not already requested with another role request currently in status OPEN \
    **THEN** in the role selection input field, the role SIMPL_USER is preselected \
    **AND** the SIMPL_USER role must be non-removable

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6323 - Dataspace Participant - Handling end user's role requests](../README.md) (Epic)

