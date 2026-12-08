<!--
key: SIMPL-5418
type: Story
summary: "[UI] Users creation page"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19579]
created: 2024-09-30
updated: 2026-12-01
-->

# SIMPL-5418 - [UI] Users creation page

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-5418 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager (T1UAR_M)* role in a dataspace participant, viewing the users creation page

**I want to**

see a submission form where I have to specify the fields for creating a user into the participant agent. The fields are:

 - Email: a string value representing the new user email address. Expected a syntactical verification for the email (this is mandatory);

 - First Name: a string value representing the new user's first name (this is mandatory);

 - Last Name: a string value representing the new user's last name (this is mandatory);

 - Username: a string value representing the new user's username (this is mandatory);

 - \[REDACTED\] string value representing the new user's password (this is mandatory);

 - Roles: a subset of roles from a list of roles that are present into the agent;

**So that**

I can store the new user in the participant agent

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user navigates to the Users creation page, then the page displays a submission form with input fields for "Email", "First Name", "Last Name", "Username", "Password", and "Roles" with clear and concise labels.**
2. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user navigates to the Users creation page, then the "Email" field is a text input field that accepts a string value, performs syntactical verification for the email address, and the field is marked as required.**
3. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user navigates to the Users creation page, then the "First Name" field is a text input field that accepts a string value, and the field is marked as required.**
4. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user navigates to the Users creation page, then the "Last Name" field is a text input field that accepts a string value, and the field is marked as required.**
5. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user navigates to the Users creation page, then the "Username" field is a text input field that accepts a string value, and the field is marked as required.**
6. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user navigates to the Users creation page, then the "Password" field is a password input field that accepts a string value, and the field is marked as required.**
7. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user navigates to the Users creation page, then the "Roles" field is a select input field and sets multiple values.**
8. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user submits the form with valid data, then the system creates a new user with the specified email, first name, last name, username, password, and roles and redirects the user to the Users information page, displaying a success message indicating that the user was created successfully.**
9. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user submits the form with valid data, and a user with the passed email or username already exists, then the UI shows an error "A user with this username or email already exists. Please use a different email address or username"**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

