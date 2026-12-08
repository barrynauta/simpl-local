<!--
key: SIMPL-20563
type: Story
summary: "[API] Participant end user cancels a role request they opened"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-6274]
created: 2025-11-11
updated: 2026-12-01
-->

# SIMPL-20563 - [API] Participant end user cancels a role request they opened

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-20563 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This User Story is related to API defined in the API Definition task SIMPL-20598*

---

**As an**

authenticated user, with or without a role

**I want to**

via an API, cancel my submitted role requests

**So that**

I can prevent them from being reviewed

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a DELETE /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** I'm the creator of the specified role request\
    **AND** the current status of the role request is OPEN\
    **THEN** the status of the role request is updated to CANCELLED\
    **AND** I receive an API response 204 No Content
2. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a DELETE /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** I'm the creator of the specified role request\
    **AND** the current status of the role request is not OPEN\
    **THEN** I receive a 409 Conflict
3. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a DELETE /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is a valid role request in the system\
    **AND** I'm not the creator of the specified role request\
    **THEN** I receive an API response 403 Forbidden
4. **GIVEN** I am an authenticated user with any role\
    **WHEN** I send a DELETE /tier1/v2/roleRequests/{roleRequestId}\
    **AND** roleRequestId is not an existing role request in the system\
    **THEN** I receive a 404 NOT FOUND
5. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a DELETE /tier1/v2/roleRequests/{roleRequestId}\
    **AND** the API request is malformed\
    **THEN** I receive a 400 Bad Request
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a DELETE /tier1/v2/roleRequests/{roleRequestId}\
    **THEN** I receive a 401 Unauthorized response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

