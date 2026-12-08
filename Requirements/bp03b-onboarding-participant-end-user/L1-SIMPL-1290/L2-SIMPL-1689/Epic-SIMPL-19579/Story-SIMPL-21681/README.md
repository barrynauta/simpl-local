<!--
key: SIMPL-21681
type: Story
summary: "[UI] [IMPROVEMENT] SIMPL_USER role pre-selected in the create end user page in the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19579]
created: 2025-12-02
updated: 2026-12-02
-->

# SIMPL-21681 - [UI] [IMPROVEMENT] SIMPL_USER role pre-selected in the create end user page in the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-21681 (Story)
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

*This user story focuses on the improvement during the creation of the user, covered by SIMPL-5418.*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

have the role SIMPL_USER selected and non-removable in the roles selection field during the creation of a new end user

**So that**

I can ensure that new end users are allowed to use specific resources that are available to local end users

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I create a new end user\
    **THEN** in the role selection input field, the role SIMPL_USER is preselected \
    **AND** the SIMPL_USER role must be non-removable

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

