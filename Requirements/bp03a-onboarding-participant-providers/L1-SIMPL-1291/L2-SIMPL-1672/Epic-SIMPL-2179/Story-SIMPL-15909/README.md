<!--
key: SIMPL-15909
type: Story
summary: "[UI][IMPROVEMENT] Applicant dataspace participant user registration field validation refinement"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2179]
created: 2025-07-23
updated: 2026-12-01
-->

# SIMPL-15909 - [UI][IMPROVEMENT] Applicant dataspace participant user registration field validation refinement

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1672](../../README.md) (L2) › [SIMPL-2179](../README.md) (Epic) › SIMPL-15909 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*The purpose of this improvement user story is to fix, as approved in the 22/07/2025 "Defect Triage call with PSO" meeting, the linked user story SIMPL-3910, updating the Acceptance Criteria following the implemented behaviour.*

**As a**

user responsible for onboarding an applicant dataspace participant

**I want to**

fill a registration form, requesting the following fields:

- Email
- Password;
- Confirm Password;
- First Name;
- Last Name;

**So that**

I can start the process of being onboarded.

**Acceptance Criteria:**

1. **GIVEN** that I am an applicant dataspace participant user accessing the registration form\
    **WHEN** I view the form\
    **THEN** I should see input fields for:

- Email;
- Password;
- Password confirmation;
- First Name;
- Last Name;

1. **GIVEN** that I am an applicant dataspace participant user\
    **WHEN** I input data into the registration fields\
    **THEN** each of the following fields must satisfy these constraints:\
    - Email: required, valid email format, length > 0 and ≤ 255 characters\
    - \[REDACTED\]\
      - length must be between 10 and 64 characters\
      - must contain at least 1 uppercase character\
      - must contain at least 1 lowercase character\
      - must contain at least 1 special character\
      - must not contain the username\
      - must not be equal to the email address\
    - Password confirmation: required, must match the password\
    - Last Name: required, non-empty string, length ≤ 64\
    - First Name: required, non-empty string, length ≤ 64
2. **GIVEN** that all registration fields are filled with valid values\
    **WHEN** I submit the form\
    **THEN** I see the organisation and participant selection page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2179 - Starting onboarding procedure](../README.md) (Epic)

