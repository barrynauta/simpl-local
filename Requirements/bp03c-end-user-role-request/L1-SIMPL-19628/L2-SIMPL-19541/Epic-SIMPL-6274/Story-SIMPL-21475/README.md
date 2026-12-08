<!--
key: SIMPL-21475
type: Story
summary: "[UI] Participant end user views the detail of a submitted role request"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-6274]
created: 2025-11-27
updated: 2026-12-01
-->

# SIMPL-21475 - [UI] Participant end user views the detail of a submitted role request

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-21475 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an**

end user accessing the Participant’s Agent in the My Profile page, viewing the Role Request table

**I want to**

via the UI, view the detailed information of a role request I have submitted

**So that**

I can follow the review process and, if approved, see the roles that have been assigned to my user

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user viewing the Role Request paginated table in the My Profile page of the Participant Agent\
    **WHEN** I click the "Details" icon for a specific role request, regardless of its status\
    **THEN** the frontend calls API GET /tier1/v2/roleRequests/{roleRequestId} and shows the information of the selected role request:\
      id - unique id idenfying the role request\
      status - status of the role request\
      Roles requested- roles that I have requested\
      Reviewed by - if reviewed, the email of the reviewer\
      Roles assigned - if approved, the roles that have been assigned\
      Creation date - date of the role request creation\
      Last Update date- date of the last update of the role request\
    along with a "Close" button to close the detail and come back to the Role Request paginated table in the My Profile page
2. **GIVEN** I am an authenticated user viewing the details of a role request\
    **WHEN** I click the "Close" button\
    **THEN** the frontend redirects me to the paginated Role Request table in the My Profile page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

