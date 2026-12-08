<!--
key: SIMPL-24269
type: Story
summary: "[IMPROVEMENT] Delete Applicant account only after final request rejection"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24291]
created: 2026-02-20
updated: 2026-12-01
-->

# SIMPL-24269 - [IMPROVEMENT] Delete Applicant account only after final request rejection

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-24291](../README.md) (Epic) › SIMPL-24269 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story changes the behaviour described in SIMPL-10115.*

---

**As a**

Dataspace governance authority

**I want**

The background service that identifies and deletes all the onboarding requests in the state "REJECTED" to delete the applicant account only if they do not have other open onboarding requests

**So that**

I ensure that the applicant account remains valid as long as they have active pending requests

**Acceptance Criteria**

1. \[DEPRECATES the "temporary credentials" part of AC2 of SIMPL-10115\]\
    **GIVEN** that the background job is running \
    **WHEN** it detects a REJECTED onboarding request to be deleted\
    **AND** the applicant has other pending\* onboarding requests\
    **THEN** the job only deletes the onboarding request data\
    **AND** the applicant account is not deleted
2. **GIVEN** that the background job is running \
    **WHEN** it detects a REJECTED onboarding request to be deleted\
    **AND** the applicant does not have any other pending\* onboarding requests\
    **THEN** the job deletes the onboarding request data\
    **AND** the applicant account

- "Pending" in this case includes all open onboarding requests in any status except the one(s) selected for deletion

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24291 - Applicant creates multiple onboarding requests](../README.md) (Epic)

