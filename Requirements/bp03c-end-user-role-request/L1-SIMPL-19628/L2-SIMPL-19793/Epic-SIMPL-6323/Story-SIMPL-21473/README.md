<!--
key: SIMPL-21473
type: Story
summary: "[UI] Participant Tier 1 User Roles manager reviews role requests"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-6323]
created: 2025-11-27
updated: 2026-12-01
-->

# SIMPL-21473 - [UI] Participant Tier 1 User Roles manager reviews role requests

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19793](../../README.md) (L2) › [SIMPL-6323](../README.md) (Epic) › SIMPL-21473 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the Role Request Management page

**I want to**

review an open role request

**So that**

if approved, the selected roles are assigned to the end user, allowing them to use Simpl-Open functionalities.

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with the T1UAR_M role, viewing the Role Request table in the Role Request management page\
    **WHEN** I click the "Review" icon for a specific open role request\
    **THEN** the frontend displays a Review page containing the following role request information:\
        Id: The unique identifier of the role request.\
        Created by: The email address of the request creator.\
        Status: The current status of the role request.\
        Reviewed by - if reviewed, the email of the reviewer\
        Roles requested: The specific roles submitted by the user.\
        Roles already assigned: The roles already assigned to the user (if any)\
        Creation date: The date of the role request creation\
        Last update date - date of the last update of the role request  \
    **AND** the page also includes:\
      An input field to specify the roles to be assigned, which defaults to the same set of roles requested by the user\
      along with three action buttons: "Approve", "Reject", and "Back".
2. **GIVEN** I am an authenticated user with the T1UAR_M role, reviewing a role request\
    **WHEN** I manage the roles to be assigned in the designated input field on the page\
    **THEN** the frontend must allow me to remove currently selected roles and add new roles by selecting them from a dropdown list\
    **AND** the list contains only enabled roles\
    **AND** must exclude all roles that are currently assigned to the target end user
3. **GIVEN** I am an authenticated user with the T1UAR_M role, reviewing a role request\
    **WHEN** I remove all the roles to be assigned in the designated input field on the page\
    **THEN** the "Approve" button in the page is not active, preventing me from approving the request
4. **GIVEN** I am an authenticated user with the T1UAR_M role on the Role Request Management page, reviewing a role request\
    **WHEN** I fill in the roles to be assigned in the related input field and click the "Approve" button\
    **THEN** the frontend calls the PUT /roleRequests/{roleRequestId} endpoint, where the roleRequestId matches the selected request, and the payload includes the status 'APPROVED' and the rolesAssigned list, which details the roles to be assigned to the user\
    **AND** the system updates the role request status to 'APPROVED'\
    **AND** the specified roles from the input field are assigned to the corresponding end user\
    **AND** the frontend closes the Review page and returns to the Role Request Management page\
    **AND** a success message is displayed to the user
5. **GIVEN** I am an authenticated user with the T1UAR_M role on the Role Request Management page, reviewing a role request\
    **WHEN** I click the "Reject" button, regardless of the specified roles to be assigned\
    **THEN** the frontend calls the PUT /roleRequests/{roleRequestId} endpoint, where the roleRequestId matches the selected request, and the payload includes the status 'REJECTED' and the rolesAssigned list is empty\
    **AND** the system updates the role request status to 'REJECTED'\
    **AND** no changes are made to the roles currently assigned to the end user\
    **AND** the frontend closes the Review page and returns to the Role Request Management page\
    **AND** a success message is displayed
6. **GIVEN** I am an authenticated user with the T1UAR_M role on the Role Request Management page, reviewing a role request\
    **AND** I click the "Approve" or "Reject" button\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed\
    **AND** the role request is not "Approved" or "Rejected" until the action is retried successfully
7. **GIVEN** I am an authenticated user with the T1UAR_M role on the Role Request Management page, reviewing a role request\
    **WHEN** I click the "Back" button, regardless of the specified roles to be assigned\
    **THEN** the Frontend closes the Review page and returns to the Role Request Management page\
    **AND** no backend calls are performed.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6323 - Dataspace Participant - Handling end user's role requests](../README.md) (Epic)

