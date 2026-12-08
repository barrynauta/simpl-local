<!--
key: SIMPL-21480
type: Story
summary: "[UI] Participant Tier 1 User Roles manager views the detail of a role requests"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-6323]
created: 2025-11-27
updated: 2026-12-01
-->

# SIMPL-21480 - [UI] Participant Tier 1 User Roles manager views the detail of a role requests

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19793](../../README.md) (L2) › [SIMPL-6323](../README.md) (Epic) › SIMPL-21480 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the Role Request management page, viewing the Role Request table

**I want to**

via the UI, view the detailed information of a role request that has been submitted

**So that**

I can check the details of any role request, thereby establishing a chronological history of requests and related changes for the end user's profile.

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user viewing the Role Request paginated table in the My Profile page of the Participant Agent  \
    **WHEN** I click the "Details" icon for a specific role request  \
    **THEN** the page calls API GET /tier1/v2/roleRequests/{roleRequestId} and shows the information of the selected role request:  \
          Id - unique id identifying the role request  \
          Created by - the email of the creator of the role request\
          Status - status of the role request  \
          Roles requested- roles that I have requested  \
          Reviewed by - if reviewed, the email of the reviewer  \
          Roles assigned - if approved, the roles that have been assigned  \
          Creation date - date of the role request creation  \
          Last update date - date of the last update of the role request  \
        along with a "Go to review" button, visible only when the role request is in status OPEN, that redirects to the Review Page, and "Close"\
        button to close the details view and come back to the Role Request paginated table in the Role Request management page
2. **GIVEN** I am an authenticated user viewing the details of an open role request \
    **WHEN** I click the "Go to review" button  \
    **THEN** the frontend redirects me to the Role Request Review Page
3. **GIVEN** I am an authenticated user viewing the details of a role request  \
    **WHEN** I click the "Close" button  \
    **THEN** the frontend redirects me to the paginated Role Request table in the Role Request management page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6323 - Dataspace Participant - Handling end user's role requests](../README.md) (Epic)

