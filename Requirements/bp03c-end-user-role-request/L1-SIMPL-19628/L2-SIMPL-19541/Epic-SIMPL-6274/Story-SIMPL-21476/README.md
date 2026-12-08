<!--
key: SIMPL-21476
type: Story
summary: "[UI] Participant end user creates a role request"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-6274]
created: 2025-11-27
updated: 2026-12-01
-->

# SIMPL-21476 - [UI] Participant end user creates a role request

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-21476 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*Reference for terms federated end user and local end user:* Simpl-Open-Controlled Vocabulary Terms

---

**As an**

end user accessing the Participant's Agent

**I want to**

via UI to create a role request and submit it for review

**So that**

if approved, I can start operating with Simpl-Open functionalities according to the roles that have been assigned to me

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated federated user who have not yet submitted any role request viewing the Welcome Page\
    **WHEN** I click the "Create request" button to start the onboarding into the Participant's Agent\
    **THEN** the frontend displays the modal to create the role request
2. **GIVEN** I am an authenticated local end user viewing My Profile page\
    **WHEN** I click the "Create request" button \
    **THEN** the frontend displays the modal to create the role request
3. **GIVEN** I am an authenticated federated end user, who have already submitted a role request, viewing My Profile page\
    **WHEN** I click the "Create request" button \
    **THEN** the frontend displays the modal to create the role request
4. **GIVEN** I am an authenticated end user\
    **WHEN** the modal to create the role request is displayed\
    **THEN** it allows me to select a list of roles that I want to request\
    **AND** the roles that I can select exclude those already assigned or already requested with another role request\
    **AND** the list of roles contains only enabled roles\
    **AND** the modal includes a "Submit request" button\
    **AND** the modal includes a "Cancel" button
5. **GIVEN** I am an authenticated end user filling the role request form\
    **WHEN** I click the "Submit request" button\
    **THEN** the Frontend calls POST /tier1/v2/roleRequests\
    **AND** a success message is displayed\
    **AND** redirects the user to the My Profile page\
    **AND** the newly submitted role request is listed in the role request table
6. **GIVEN** I am an authenticated end user filling the role request form\
    **WHEN** I click the "Cancel" button\
    **THEN** redirects the user to the My Profile page without performing any calls to the backend.
7. **GIVEN** I am an authenticated end user filling the role request form\
    **AND** I click the "Submit request" button\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed\
    **AND** the role request is not created until the action is retried successfully

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

