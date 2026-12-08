<!--
key: SIMPL-3910
type: Story
summary: "[UI] [Improvement] Applicant dataspace participant user requests for onboarding credentials"
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2179]
created: 2024-08-26
updated: 2026-12-01
-->

# SIMPL-3910 - [UI] [Improvement] Applicant dataspace participant user requests for onboarding credentials

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1672](../../README.md) (L2) › [SIMPL-2179](../README.md) (Epic) › SIMPL-3910 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves the password rules for the form submission of the temporary users credentials. Related to *`_`SIMPL-2815*`_`*

**As A**

user responsible for onboarding an applicant dataspace participant

**I want to**

fill a registration form, requesting the following fields:

- Email;
- Organization name;
- Participant type (one between Consumer, Application Provider, Data Provider, Infrastructure Provider);
- Surname;
- Name;
- Username;
- Password (with password confirmation);

and then get:

- a greetings page showing my login credentials;
- a link to navigate to the onboarding request submission form.

**So that**

I can start the process of being onboarded

**Acceptance Criteria:**

1. **An applicant dataspace participant user accessing the registration form, should see input fields for:**
    1.     **Email;**
    2.     **Organization name;**
    3.     **Participant type;**
    4.     **Surname;**
    5.     **Name;**
    6.     **Username;**
    7.     **Password;**
    8.     **Password confirmation.**
2. **An applicant dataspace participant user provides the input for all required fields:**
    1.     **Email - must be a valid email format;**
    2.     **Organization name - an arbitrary string of length greater than 0;**
    3.     **Participant type - a selected element from a combo box composed by Consumer, Application Provider, Data Provider, Infrastructure Provider;**
    4.     **Surname - an arbitrary string of length greater than 0;**
    5.     **Name - an arbitrary string of length greater than 0;**
    6.     **Username - an arbitrary string of length greater than 0;**
    7.     **Password - must match the password confirmation**
    8.     **Password rules:**
        1. **must be at least 10 characters;**
        2. **must be at most 64 characters;**
        3. **must not contain Email, Organization name, Surname, Name, Username portions greater than 4 characters;**
        4. **must have at least 1 uppercase character (A-Z);**
        5. **must have at least 1 lowercase character (a-z);**
        6. **must have at least 1 numeric character (0-9);**
        7. **must have at least 1 special character (!"#$%&'()**+,-./:;\<=>?@\[\]^\_\`{|}~);\*`*`{\*}
    9.     **Password confirmation - must match the password.**
3. **When an applicant dataspace participant user submits the registration form, should receive a greetings page displaying the login credentials.**
4. **When an applicant dataspace participant user submits a form with any value that is not following the format description, the submission will be halted and an error message will be displayed.**
5. **An applicant dataspace participant user receives the login credentials on the greetings page and by clicking on the provided link, he/she should be navigated to the application submission form.**
6. **Until every fields aren't fulfilled with valid data the "Create Credentials" submit button is disabled, inhibiting the credential creation to be finalized.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2179 - Starting onboarding procedure](../README.md) (Epic)

