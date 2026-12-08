<!--
key: SIMPL-4508
type: Story
summary: "[UI] Identity Attributes local copy information page - filtering"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19583]
created: 2024-09-10
updated: 2026-12-01
-->

# SIMPL-4508 - [UI] Identity Attributes local copy information page - filtering

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19583](../README.md) (Epic) › SIMPL-4508 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant, in the Identity Attribute local copy information page, viewing the local identity attributes table list

**I want to**

have a filter section where I can specify either the "Name", "Code or "Last update date" for the Identity Attributes I'm looking for

**So that**

I view only the Identity Attributes I'm looking for

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in the participant, when the user is viewing the Identity Attribute local copy information page, then a filter section is displayed above the Identity Attributes table list, containing input fields for "Name", "Code", and "Last update date" filters.**
2. **Given that the user is logged in with the T1UAR_M role in the participant, when the user enters a value in the "Name" filter input field and clicks the "Apply" button, then the system filters the Identity Attributes table list to display only the Identity Attributes whose name contains the entered value.**
3. **Given that the user is logged in with the T1UAR_M role in the participant, when the user enters a value in the "Code" filter input field and clicks the "Apply" button, then the system filters the Identity Attributes table list to display only the Identity Attributes whose code matches the entered value.**
4. **Given that the user is logged in with the T1UAR_M role in the participant, when the user enters a value in the "Last update date" filter input field and clicks the "Apply" button, then the system filters the Identity Attributes table list to display only the Identity Attributes whose last update date matches the entered value.**
5. **Given that the user is logged in with the T1UAR_M role in the participant, when the user applies a filter, then the system updates the paginated list of Identity Attributes to reflect the filtered results, and the pagination control is updated accordingly.**
6. **Given that the user is logged in with the T1UAR_M role in the participant, when the user clears the filter input fields and clicks the "Apply" button, then the system resets the Identity Attributes table list to display all Identity Attributes, and the pagination control is updated accordingly.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles](../README.md) (Epic)

