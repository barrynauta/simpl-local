<!--
key: SIMPL-1148
type: Story
summary: "[UI] Onboarding administration dashboard for NOTARY role - viewing Identity Attributes for applicant partipant"
status: Ready for DG Acceptance
priority: Medium
impact_on: Business
release: [Minor Release Q3-2024]
parents: [SIMPL-464]
created: 2024-06-28
updated: 2026-12-01
-->

# SIMPL-1148 - [UI] Onboarding administration dashboard for NOTARY role - viewing Identity Attributes for applicant partipant

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1286](../../../README.md) (L1) › [SIMPL-1681](../../README.md) (L2) › [SIMPL-464](../README.md) (Epic) › SIMPL-1148 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier 2 authorization operator* role, in the onboarding administration dashboard, viewing a specific onboarding request information page not yet approved or rejected

**I want to**

See a paginated table list of Identity Attributes assigned to the Participant Type selected by the applicant dataspace participant

**So that**

I view which Identity Attributes are available to be distributed to the applicant participant

**Acceptance Criteria:**

1.  **Given that the user is logged in with the NOTARY role, and is viewing a specific onboarding request information page not yet approved or rejected, then the system displays a paginated table list of enabled Identity Attributes assignable to the selected applicant participant (driven by the applicant participant selected Participant Type).**
2. **Given that the paginated table list of Identity Attributes is displayed, when the user navigates through the pagination, then the system loads the next set of Identity Attributes assignable to the applicant participant, and displays them in the table list.**
3. **Given that the paginated table list of Identity Attributes is displayed, then each row in the table list contains the following information: Identity Attribute Identifier, Code, and a boolean indicator showing whether the Identity Attribute is assignable to a participant's local role.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-464 - Dataspace governance authority selects attributes for onboarded participant](../README.md) (Epic)

