<!--
key: SIMPL-4513
type: Story
summary: "[UI] Agent users information page - filtering"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19579]
created: 2024-09-10
updated: 2026-12-01
-->

# SIMPL-4513 - [UI] Agent users information page - filtering

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-4513 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant, in the users information page, viewing the users table list

**I want to**

have a filter section where I can specify "Email", "First Name", "Last Name" or "Username" for the user I'm looking for

**So that**

I view only the users I'm looking for

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in the participant, when the user views the users information page, then a filter section is displayed above the users table list, containing input fields for "Email", "First Name", "Last Name", and "Username" filters.**
2. **Given that the user is logged in with the T1UAR_M role in the participant, when the user enters a value in the "Email" filter input field and clicks the "Apply" button, then the system filters the users table list to display only the users whose email address contains the entered value.**
3. **Given that the user is logged in with the T1UAR_M role in the participant, when the user enters a value in the "First Name" filter input field and clicks the "Apply" button, then the system filters the users table list to display only the users whose first name contains the entered value.**
4. **Given that the user is logged in with the T1UAR_M role in the participant, when the user enters a value in the "Last Name" filter input field and clicks the "Apply" button, then the system filters the users table list to display only the users whose last name contains the entered value.**
5. **Given that the user is logged in with the T1UAR_M role in the participant, when the user enters a value in the "Username" filter input field and clicks the "Apply" button, then the system filters the users table list to display only the users whose username contains the entered value.**
6. **Given that the user is logged in with the T1UAR_M role in the participant, when the user applies a filter, then the system updates the paginated list of users to reflect the filtered results, and the pagination control is updated accordingly.**
7. **Given that the user is logged in with the T1UAR_M role in the participant, when the user clears the filter input fields and clicks the "Apply" button, then the system resets the users table list to display all users, and the pagination control is updated accordingly.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

