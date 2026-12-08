<!--
key: SIMPL-18603
type: Story
summary: "[UI][IMPROVEMENT] Applicant dataspace participant user registration flow without greetings page"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2179]
created: 2025-09-22
updated: 2026-12-01
-->

# SIMPL-18603 - [UI][IMPROVEMENT] Applicant dataspace participant user registration flow without greetings page

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1672](../../README.md) (L2) › [SIMPL-2179](../README.md) (Epic) › SIMPL-18603 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user responsible for onboarding an applicant dataspace participant

**I want to**

via a UI, fill a registration form, requesting the following details:

1. Email
2. Organization name
3. Participant type (one between Consumer, Application Provider, Data Provider, Infrastructure Provider)
4. Surname
5. Name
6. Username
7. Password (with password confirmation)

**So that**

I can complete registration and then log in with the credentials I just created to proceed with the onboarding request submission

**Acceptance Criteria:**

1. **GIVEN** that I am an applicant dataspace participant user accessing the registration form\
    **WHEN** I view the form\
    **THEN** I should see input fields for:
    1. Email
    2. Organization name
    3. Participant type (combo box with values: Consumer, Application Provider, Data Provider, Infrastructure Provider)
    4. Surname
    5. Name
    6. Username
    7. Password
    8. Password confirmation
2. **GIVEN** that I am an applicant dataspace participant user\
    **WHEN** I input data into the registration fields\
    **THEN** each of the following fields must satisfy these constraints:
    1. Email: required, valid email format, length > 0 and ≤ 255 characters
    2. Organization name: required, non-empty string, length ≤ 255
    3. Participant type: required, selected from predefined options
    4. Surname: required, non-empty string, length ≤ 255
    5. Name: required, non-empty string, length ≤ 255
    6. Username: required, non-empty string, length ≤ 255
    7. \[REDACTED\]
        1. must match the password confirmation
        2. must be between 10 and 64 characters
        3. must not contain substrings of more than 4 characters matching parts of: Email, Organization name, Surname, Name, Username
        4. must contain at least:
            1. 1 uppercase letter
            2. 1 lowercase letter
            3. 1 number
            4. 1 special character `` (!"#$%&'()+,-./:;<=>?@[]^_` ``{{ {|}\
            ~)}}
            1. Password confirmation: required, must match the password
3. **GIVEN** that all registration fields are filled with valid values\
    **WHEN** I submit the form\
    **THEN** the system completes the registration\
    **AND** I am redirected to the login page\
    **AND** I must log in with the credentials I just submitted to continue to the onboarding request submission form.
4. **GIVEN** that the previous flow displayed a greetings page with login credentials\
    **WHEN** I submit the form\
    **THEN** that greetings page is no longer shown in this flow.
5. **GIVEN** that any input field is left empty or contains an invalid format\
    **WHEN** I try to submit the registration form\
    **THEN** the "Create Credentials" button remains disabled\
    **AND** field-level error messages are displayed, guiding me to correct the inputs.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2179 - Starting onboarding procedure](../README.md) (Epic)

