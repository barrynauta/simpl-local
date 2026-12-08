<!--
key: SIMPL-23114
type: Story
summary: "[API] [IMPROVEMENT] Participant end user creates a role request"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
parents: [SIMPL-6274]
created: 2026-01-16
updated: 2026-12-01
-->

# SIMPL-23114 - [API] [IMPROVEMENT] Participant end user creates a role request

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-23114 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This User Story is an improvement of the development covered by SIMPL-20561.*

*The improvement consists of changing AC6 to prevent end users from creating a role request for a role that has already been requested via another role request currently in status OPEN.*

*API Definition task SIMPL-20598*

---

**As an**

authenticated user, with or without a role

**I want to**

via an API, create a new role request in my participant's Agent

**So that**

if approved, I can use Simpl-Open functionalities according to the roles assigned to my user

**Acceptance Criteria:**

1. \[DEPRECATES AC6 of SIMPL-20561\] \
    **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a POST /tier1/v2/roleRequests request\
    **AND** one or more roles specified in the payload are already requested with another role request currently in status OPEN\
    **THEN** the API returns HTTP 422 Unprocessable Entity

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

