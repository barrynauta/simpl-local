<!--
key: SIMPL-24268
type: Story
summary: "[UI][IMPROVEMENT] Notary sees the organisation name in the onboarding request list and details page"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24291]
created: 2026-02-20
updated: 2026-12-01
-->

# SIMPL-24268 - [UI][IMPROVEMENT] Notary sees the organisation name in the onboarding request list and details page

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-24291](../README.md) (Epic) › SIMPL-24268 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

User with NOTARY role, willing to review onboarding requests

**I want to**

See the organisation name in the onboarding request list and details page

**So that**

I can identify and differentiate between multiple onboarding requests submitted by the same applicant

**Acceptance Criteria**

1. **GIVEN** that I am logged in as NOTARY\
    **WHEN** I open the list of onboarding requests (onboarding/administration page)\
    **THEN** the table has a column "Organisation name" where I can see the organisation name for each onboarding request\
    **AND** I can filter the table by organisation name
2. **GIVEN** that I am logged in as NOTARY\
    **WHEN** I open the details of an onboarding request (onboarding/administration/{onboardingRequestId} page)\
    **THEN** the page shows the organisation name for the onboarding request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24291 - Applicant creates multiple onboarding requests](../README.md) (Epic)

