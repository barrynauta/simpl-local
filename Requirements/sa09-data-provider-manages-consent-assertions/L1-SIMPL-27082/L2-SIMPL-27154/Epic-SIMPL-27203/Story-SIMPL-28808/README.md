<!--
key: SIMPL-28808
type: Story
summary: "[API][IMPROVEMENT] Simpl-Open user to retrieve participant details"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27203]
created: 2026-06-15
updated: 2026-12-01
-->

# SIMPL-28808 - [API][IMPROVEMENT] Simpl-Open user to retrieve participant details

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-27082](../../../README.md) (L1) › [SIMPL-27154](../../README.md) (L2) › [SIMPL-27203](../README.md) (Epic) › SIMPL-28808 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story improves SIMPL-17522 by allowing a user with the SIMPL_USER role to retrieve the participant details of the agent of their organisation. In the context of consent management, this API will be used to populate the participant party of the assertion during creation.*

---

**As a**

Simpl-Open user with the SIMPL_USER role

**I want to**

via an API, request information about the participant linked to my organisations's agent

**So that**

So that I can obtain the participant's organisation details and identifiers, and get a clearer overview of my organisation's presence in the dataspace

**Acceptance Criteria**

1. **GIVEN** I am logged in with the SIMPL_USER role\
    **AND** my organisation's agent is onboarded\
    **WHEN** I send a GET /participant request\
    **THEN** the API returns HTTP 200 OK \[SEE *SIMPL-17522 for the details of the repsonse\]*
2. **GIVEN** I am logged in without the SIMPL_USER role\
    **WHEN** I send a GET /participant request\
    **THEN** the API returns a 403 response
3. **GIVEN** I am not logged in\
    **WHEN** I send a GET /participant request\
    **THEN** the API returns a 401 response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27203 - Data Provider creates a resource consent assertion](../README.md) (Epic)

