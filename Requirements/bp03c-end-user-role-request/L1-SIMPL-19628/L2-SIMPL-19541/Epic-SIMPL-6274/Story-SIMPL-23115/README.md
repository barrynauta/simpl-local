<!--
key: SIMPL-23115
type: Story
summary: "[UI] [IMPROVEMENT] Participant end user creates a role request"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-6274]
created: 2026-01-16
updated: 2026-12-01
-->

# SIMPL-23115 - [UI] [IMPROVEMENT] Participant end user creates a role request

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-23115 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This User Story is an improvement of the development covered by SIMPL-21476.*

*The improvement consists of changing AC4 to hide from the list of available roles the ones that have already been requested with another role request currently in status OPEN.*

---

**As an**

end user accessing the Participant's Agent

**I want to**

create and submit a role request via UI for review

**So that**

if approved, I can start operating with Simpl-Open functionalities according to the roles that have been assigned to me

**Acceptance Criteria:**

1. \[Deprecates AC4 of SIMPL-21476\]\
    **GIVEN** I am an authenticated end user\
    **WHEN** the role request creation page is displayed\
    **THEN** the page allows me to select a list of roles that I want to request\
    **AND** the roles that I can select exclude those already assigned or already requested with another role request currently in status OPEN\
    **AND** the list of roles contains only enabled roles\
    **AND** the page includes a "Submit request" button\
    **AND** the page includes a "Cancel" button

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

