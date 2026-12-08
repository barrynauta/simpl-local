<!--
key: SIMPL-4510
type: Story
summary: "[UI] Agent roles information page - filtering"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19575]
created: 2024-09-10
updated: 2026-12-01
-->

# SIMPL-4510 - [UI] Agent roles information page - filtering

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-4510 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant, in the Roles information page, viewing the roles table list

**I want to**

have a filter section where I can specify either the "Name" or "Description" for the roles I'm looking for

**So that**

I view only the roles I'm looking for

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in the participant's agent, when the user views the Roles information page, then a filter section is displayed above the roles table list, containing input fields for "Name" and "Description" filters.**
2. **Given that the user is logged in with the T1UAR_M role in the participant's agent, when the user enters a value in the "Name" filter input field and clicks the "Apply" button, then the system filters the roles table list to display only the roles whose name contains the entered value.**
3. **Given that the user is logged in with the T1UAR_M role in the participant's agent, when the user enters a value in the "Description" filter input field and clicks the "Apply" button, then the system filters the roles table list to display only the roles whose description contains the entered value.**
4. **Given that the user is logged in with the T1UAR_M role in the participant's agent, when the user applies a filter, then the system updates the paginated list of roles to reflect the filtered results, and the pagination control is updated accordingly.**
5. **Given that the user is logged in with the T1UAR_M role in the participant's agent, when the user clears the filter input fields and clicks the "Apply" button, then the system resets the roles table list to display all roles, and the pagination control is updated accordingly.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

