<!--
key: SIMPL-31415
type: Epic
summary: Applicant deletes onboarding requests
status: In Progress
priority: Low
epic_name: Applicant deletes onboarding requests
requirement_type: [Functional]
parents: [SIMPL-31413]
children: [SIMPL-31018, SIMPL-31515]
created: 2026-08-11
updated: 2026-12-03
-->

# SIMPL-31415 - Applicant deletes onboarding requests

> **Trace:** [SA10 · SIMPL-31414](../../../README.md) (L0) › [SIMPL-31412](../../README.md) (L1) › [SIMPL-31413](../README.md) (L2) › SIMPL-31415 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Applicant deletes onboarding requests**

<!-- field: description -->
## Description

**Applicant deletes onboarding requests**

**As an**

Applicant

**I want to**

delete an onboarding request I submitted while it is still under review

**so that**

I can withdraw a request I no longer need

**Acceptance Criteria:**

1. **GIVEN** I am an Applicant, with an onboarding request that has not yet been approved or rejected\
    **WHEN** I request the deletion of the onboarding request \
    **THEN** the onboarding request and its associated data (including all the updated documents) are removed from the system
2. **GIVEN** I am an Applicant\
    **WHEN** I consult an onboarding request  that has already been approved or rejected\
    **THEN** I cannot request the deletion of it

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31413 - Applicant deletes onboarding requests](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31018 - \[UI\] Applicant deletes an onboarding request](Story-SIMPL-31018/README.md) (Story)
- 🔗 [SIMPL-31515 - \[API\] Applicant deletes an onboarding request](Story-SIMPL-31515/README.md) (Story)

