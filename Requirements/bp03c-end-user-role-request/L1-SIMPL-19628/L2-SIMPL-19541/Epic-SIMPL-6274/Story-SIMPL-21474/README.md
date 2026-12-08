<!--
key: SIMPL-21474
type: Story
summary: "[UI] Participant end user views the My Profile section in the Participant's agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-6274]
created: 2025-11-27
updated: 2026-12-01
-->

# SIMPL-21474 - [UI] Participant end user views the My Profile section in the Participant's agent

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-21474 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story covers the My Profile page displayed by the frontend to local end users and federated end users who have submitted at least one role request.*

*To Federated End Users who have not yet submitted any role request will be shown a Welcome Page instead (covered by SIMPL-21478).*

*Reference for terms federated end user and local end user* Simpl-Open-Controlled Vocabulary Terms

---

**As an**

end user accessing the Participant's Agent,

**I want to**

have a UI that displays the roles assigned to my user profile and the role requests that I have submitted

**So that**

I have a clear overview of the actions I am authorised to perform based on the roles that have been assigned, alongside the ability to submit further role requests.

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user of the Participant Agent\
    **AND** I have roles assigned\
    **WHEN** I navigate to the My Profile page\
    **THEN** the frontend displays the My Profile Page showing two sections, roles assigned to my user profile and role requests that I have submitted.
2. **GIVEN** I am an authenticated user of the Participant Agent\
    **AND** I have no roles assigned\
    **AND** I have already submitted a role request\
    **WHEN** I navigate to the My Profile page\
    **THEN** the frontend displays the My Profile Page showing two sections, roles assigned to my user profile and role requests that I have submitted.
3. **GIVEN** I am an authenticated user of the Participant Agent\
    **WHEN** I navigate to the My Profile page\
    **THEN** in the role section, the page displays the current list of roles assigned to my user profile (by calling endpoint GET /tier1/v2/user)
4. **GIVEN** I am an authenticated user of the Participant Agent\
    **WHEN** I navigate to the My Profile page\
    **THEN** in the role request section, the page displays a paginated table of role requests submitted with column headings: "id", "Status", "Creation Date", "Last Update Date", "Actions" along with a "Create request" button
5. **GIVEN** I am an authenticated user viewing the My Profile page of the Participant Agent\
    **WHEN** I navigate through the Role Request paginated list\
    **THEN** the frontend calls endpoint GET /tier1/v2/user/roleRequests\
    **AND** the table displays a paginated list of roles with their corresponding values for "id", "Status", "Creation Date", "Last Update Date", and "Actions" contains icons for viewing details and cancelling the role request (cancelling icon is visible if the role request is in status OPEN)
6. **GIVEN** I am an authenticated user viewing the My Profile page of the Participant Agent\
    **WHEN** I specify a filter (by status) on the Role Request paginated table\
    **THEN** the system filters the role requests table to display only the items that match the selected filter criteria.
7. **GIVEN** I am an authenticated user viewing the My Profile page of the Participant Agent\
    **WHEN** I specify a sort criterion (createdTimestamp) on the Role Request paginated table\
    **THEN** the system sorts the role requests table to display items reflecting the sorting criterion.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

