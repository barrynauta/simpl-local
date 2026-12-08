<!--
key: SIMPL-3239
type: Story
summary: "[UI] Participant detail page - identity attributes - filtering"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-10590]
created: 2024-07-31
updated: 2026-12-01
-->

# SIMPL-3239 - [UI] Participant detail page - identity attributes - filtering

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-12197](../../README.md) (L2) › [SIMPL-10590](../README.md) (Epic) › SIMPL-3239 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* role in the Dataspace Governance Authority, in the Participants Management page, viewing a participant detail information page, interacting with the Identity Attributes table list

**I want to**

have a filter section where I can specify the Name, the Code or the Last Update Date for the Identity Attribute I'm looking for

**So that**

I view only the Identity Attributes I'm looking for

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M in the Dataspace Governance Authority, when the user is viewing the participant detail information page, then a filter section is displayed above the Identity Attributes table list, containing input fields for "Name" and "Code" filters.**
2. **Given that the user is logged in with the IATTR_M in the Dataspace Governance Authority, when the user enters a value in the "Name" filter input field and clicks the "Apply" button, then the system filters the Identity Attributes table list to display only the Identity Attributes whose Name contains the entered value.**
3. **Given that the user is logged in with the IATTR_M in the Dataspace Governance Authority, when the user enters a value in the "Code" filter input field and clicks the "Apply" button, then the system filters the Identity Attributes table list to display only the Identity Attributes whose code matches the entered value.**
4. **Given that the user is logged in with the IATTR_M in the Dataspace Governance Authority, when the user enters a value in the "Last Update Date" filter input field and clicks the "Apply" button, then the system filters the Identity Attributes table list to display only the Identity Attributes whose code matches the entered value. This filter has two options: "Fixed Date" where the values have to match the exact inputed date and "Date Range", where an interval of dates is specified and the results have a date in the interval selected.**
5. **Given that the user is logged in with the IATTR_M in the Dataspace Governance Authority, when the user applies a filter, then the system updates the paginated list of Identity Attributes to reflect the filtered results, and the pagination control is updated accordingly.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10590 - Governance Authority assigns identity attributes to participants](../README.md) (Epic)

