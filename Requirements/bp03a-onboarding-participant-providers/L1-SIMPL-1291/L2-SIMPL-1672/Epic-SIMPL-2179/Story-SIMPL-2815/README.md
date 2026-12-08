<!--
key: SIMPL-2815
type: Story
summary: "[UI] Improvement on Applicant dataspace participant user requests for onboarding credentials"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-2179]
created: 2024-07-12
updated: 2026-12-01
-->

# SIMPL-2815 - [UI] Improvement on Applicant dataspace participant user requests for onboarding credentials

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1672](../../README.md) (L2) › [SIMPL-2179](../README.md) (Epic) › SIMPL-2815 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an applicant dataspace participant, responsible for onboarding the applicant dataspace participant

**I want to**

to fill a registration form, requesting the following fields:

- Email;
- Organization name;
- Participant type (one between Consumer, Application Provider, Data Provider, Infrastructure Provider);
- Surname;
- Name;
- Username;
- Password (with password confirmation);

**So that**

I get:

- a greetings page showing my login credentials;
- a link to navigate to the application submission form.

**Acceptance Criteria:**

1. **An applicant dataspace participant user accessing the registration form, should see input fields for:**
    1.     **Email;**
    2.     **Organization name;**
    3.     **Participant type;**
    4.     **Surname;**
    5.     **Name;**
    6.     **Username;**
    7.     **Password;**
    8.     **Password confirmation.**
2. **An applicant dataspace participant user provides the input for all required fields:**
    1.     **Email - must be a valid email format;**
    2.     **Organization name - an arbitrary string of length greater than 0;**
    3.     **Participant type - a selected element from a combo box composed by Consumer, Application Provider, Data Provider, Infrastructure Provider;**
    4.     **Surname - an arbitrary string of length greater than 0;**
    5.     **Name - an arbitrary string of length greater than 0;**
    6.     **Username - an arbitrary string of length greater than 0;**
    7.     **Password - must match the password confirmation**
    8.     **Password rules: must be at least 8 characters; must contain at least a capital letter and at least a lowercase letter; must contain at least one number; must contain at least one special character/symbol**
    9.     **Password confirmation - must match the password.**
3. **When an applicant dataspace participant user submits the registration form, should receive a greetings page displaying the login credentials.**
4. **When an applicant dataspace participant user submits a form with any value that is not following the format description, the submission will be halted and an error message will be displayed.**
5. **An applicant dataspace participant user receives the login credentials on the greetings page and by clicking on the provided link, he/she should be navigated to the application submission form.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2179 - Starting onboarding procedure](../README.md) (Epic)

