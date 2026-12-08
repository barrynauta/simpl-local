<!--
key: SIMPL-23296
type: Story
summary: "[API] Authenticated applicant user retrieves their basic user information"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2026-01-21
updated: 2026-12-01
-->

# SIMPL-23296 - [API] Authenticated applicant user retrieves their basic user information

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-23296 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Applicant user, authenticated into the onboarding application

**I want to**

via an API, retrieve my basic user information

**So that**

I have a full overview of my profile during my sessions

**Acceptance Criteria**

1. **GIVEN** that I am an authenticated user\
    **WHEN** I call GET /user\
    **THEN** I obtain a 200 OK response\
    **AND** the response contains\
    my first name\
    my last name\
    my email\
    my roles\
    the authentication provider (EIDAS or SIMPL_AUTH) that I used to login into the application
2. **GIVEN** that I am not authenticated\
    **WHEN** I call GET /user\
    **THEN** I obtain a 401 Unauthorized response
3. **GIVEN** that I am authenticated\
    **WHEN** I call GET /user\
    **AND** an expected error occurs (such as networking issues or unavailable backend APIs)\
    **THEN** I obtain a 500 Internal Server error

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

