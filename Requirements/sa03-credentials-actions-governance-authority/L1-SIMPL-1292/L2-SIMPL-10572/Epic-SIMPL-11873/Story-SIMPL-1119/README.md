<!--
key: SIMPL-1119
type: Story
summary: "[UI] Governance Authority views participants management page"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-11873]
created: 2024-06-26
updated: 2026-12-01
-->

# SIMPL-1119 - [UI] Governance Authority views participants management page

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-1119 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* \_\_ role in the Dataspace Governance Authority, in the Participants Management page, viewing the onboarded participants table list

**I want to**

see a table list with this heading:

- participant name
- participant type
- applicant user email
- onboarding date

**So that**

I view the paginated list of defined onboarded participants in the dataspace

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the Participants Management page, then the page displays an empty table with the correct column headings: "Participant name", "Participant Type", "Applicant user email", and "Onboarding date".**
2. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the Participants Management page and there are onboarded participants defined, then the table displays a paginated list of onboarded participants with their corresponding values for "Participant name", "Participant Type", "Applicant user email", and "Onboarding date".**
3. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the Participants Management page, then the table displays a pagination control that allows the user to navigate through the list of onboarded participants.**
4. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the Participants Management page, then the table displays a consistent and readable format for dates in the "Onboarding date" column.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

