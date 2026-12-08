<!--
key: SIMPL-1120
type: Story
summary: "[UI] Governance Authority filters participants list"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-11873]
created: 2024-06-26
updated: 2026-12-01
-->

# SIMPL-1120 - [UI] Governance Authority filters participants list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-1120 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 authorization operator* role in the Dataspace Governance Authority, in the Participants Management page, viewing the onboarded participants table list

**I want to**

have a filter section where I can specify the participants I'm looking for.

The filtering is done by:

- participant type
- participant name
- applicant user email
- onboarding date

**So that**

I view only the participants I'm looking for

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user is viewing the Participants Management page, then a filter section is displayed above the onboarded participants table list, containing input fields for "Participant type", "Participant name", "Applicant user email", and "Onboarding date" filters.**
2. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user selects a value in the "Participant type" filter input field and clicks the "Apply" button, then the system filters the onboarded participants table list to display only the participants that match the selected participant type.**
3. **Given that the user is logged in with the IATTR_M in the Dataspace Governance Authority, when the user enters a value in the "Participant name" filter input field and clicks the "Apply" button, then the system filters the onboarded participants table list to display only the participants whose name contains the entered value.**
4. -**Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user enters a value in the "Applicant user email" filter input field and clicks the "Apply" button, then the system filters the onboarded participants table list to display only the participants whose applicant user email matches the entered value.**-
5. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user selects a date range in the "Onboarding date" filter input field and clicks the "Apply" button, then the system filters the onboarded participants table list to display only the participants whose onboarding date falls within the selected date range.**
6. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user applies a filter, then the system updates the paginated list of onboarded participants to reflect the filtered results, and the pagination control is updated accordingly.**
7. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user clears the filter input fields and clicks the "Apply" button, then the system resets the onboarded participants table list to display all onboarded participants, and the pagination control is updated accordingly.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

