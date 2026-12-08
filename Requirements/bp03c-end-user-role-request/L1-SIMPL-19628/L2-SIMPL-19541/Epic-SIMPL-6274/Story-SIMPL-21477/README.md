<!--
key: SIMPL-21477
type: Story
summary: "[UI] Participant end user cancels an open role request"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-6274]
created: 2025-11-27
updated: 2026-12-01
-->

# SIMPL-21477 - [UI] Participant end user cancels an open role request

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-21477 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an**

end user accessing the Participant’s Agent in the My Profile page, viewing the Role Request table

**I want to**

via the UI, cancel an open role request I have submitted

**So that**

I can prevent it from being reviewed

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user\
    **AND** I'm viewing the Role Request paginated table in the My Profile page\
    **WHEN** I click the "Cancel" icon on an 'OPEN' role request displayed in the table\
    **THEN** a confirmation dialog is displayed, asking to confirm the cancellation of the role request.
2. **GIVEN** I am an authenticated user,\
    **AND** I'm cancelling an open role request that I've submitted\
    **WHEN** I confirm the cancel action\
    **THEN** the page calls DELETE /tier1/v2/roleRequests/{roleRequestId} with a request param roleRequestId corresponding to the unique id of the role request I selected\
    **AND** a success message is displayed\
    **AND** in the role request table, the status of the role request is 'CANCELLED'
3. **GIVEN** I am an authenticated user\
    **AND** I'm cancelling an open role request that I've submitted\
    **AND** I confirm the delete action\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed\
    **AND** the role request is not cancelled until the action is retried successfully

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

