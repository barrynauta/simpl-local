<!--
key: SIMPL-20635
type: Story
summary: "[API] Authenticated user retrieves their basic user information"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-6274]
created: 2025-11-12
updated: 2026-12-01
-->

# SIMPL-20635 - [API] Authenticated user retrieves their basic user information

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-20635 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open authenticated user

**I want to**

via an API, retrieve my basic user information

**So that**

I have a full overview of my profile during my sessions

**Acceptance Criteria**

1. **GIVEN** that I am an authenticated user\
    **WHEN** I call GET /user\
    **THEN** I obtain a 200 OK response\
    **AND** the response contains\
    my first name\
    my last name\
    my email\
    my roles \*\
    the authentication provider (EIDAS or SIMPL_AUTH) that I used to login into the application
2. **GIVEN** that I am not authenticated\
    **WHEN** I call GET /user\
    **THEN** I obtain a 401 Unauthorized response
3. **GIVEN** that I am authenticated\
    **WHEN** I call GET /user\
    **AND** an expected error occurs\
    **THEN** I obtain a 500 Internal Server error

*\* roles are retrieved from the current user session by inspecting the JWT token*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

