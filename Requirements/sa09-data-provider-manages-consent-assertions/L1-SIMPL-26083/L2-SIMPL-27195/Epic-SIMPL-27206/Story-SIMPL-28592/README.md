<!--
key: SIMPL-28592
type: Story
summary: "[API] Data Provider returns consent assertion status"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-27206]
created: 2026-06-05
updated: 2026-12-01
-->

# SIMPL-28592 - [API] Data Provider returns consent assertion status

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-26083](../../../README.md) (L1) › [SIMPL-27195](../../README.md) (L2) › [SIMPL-27206](../README.md) (Epic) › SIMPL-28592 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open component

**I want to**

via API, retrieve the status of a consent assertion by its identifier

**So that**

access control decisions can be enforced based on the current assertion status

**Acceptance Criteria**

1. **GIVEN** I am any caller\
    **WHEN** I invoke the GET /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** the consentAssertionId corresponds to an existing assertion\
    **THEN** I obtain a 200 OK response\
    **AND** the body of the response contains the overall status of the assertion.
2. **GIVEN** I am any caller\
    **WHEN** I invoke the GET /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** the consentAssertionId does not correspond to an existing assertion\
    **THEN** I obtain a 404 Not Found response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27206 - Data Provider withdraws and reactivates consent assertions](../README.md) (Epic)

