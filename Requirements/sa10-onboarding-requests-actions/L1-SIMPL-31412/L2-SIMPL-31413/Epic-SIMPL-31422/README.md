<!--
key: SIMPL-31422
type: Epic
summary: Governance Authority deletes onboarding requests
status: In Progress
priority: Low
epic_name: Governance Authority deletes onboarding requests
requirement_type: [Functional]
parents: [SIMPL-31413, SIMPL-31420]
children: [SIMPL-31019, SIMPL-31514, SIMPL-32181]
created: 2026-08-11
updated: 2026-12-03
-->

# SIMPL-31422 - Governance Authority deletes onboarding requests

> **Trace:** [SA10 · SIMPL-31414](../../../README.md) (L0) › [SIMPL-31412](../../README.md) (L1) › [SIMPL-31413](../README.md) (L2) › SIMPL-31422 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Governance Authority deletes onboarding requests**

<!-- field: description -->
## Description

**As a**

Governance Authority representative

**I want to**

delete an approved or rejected onboarding request

**so that**

I can remove onboarding requests that are no longer needed without affecting participants already operating in the dataspace.

**Acceptance Criteria**

1. **GIVEN** I am a Governance Authority user with the appropriate role\
    **AND** an onboarding request has been approved and is linked to an onboarded participant\
    **WHEN** I request the deletion of that onboarding request\
    **THEN** the onboarding request is removed from the system\
    **AND** the participant continues operating within the dataspace without reference to the deleted onboarding request
2. **GIVEN** I am a Governance Authority user with the appropriate role\
    **AND** an onboarding request has been rejected **WHEN** I request the deletion of that onboarding request\
    **THEN** the onboarding request is removed from the system

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31413 - Applicant deletes onboarding requests](../README.md) (L2 Requirement)
- 🔗 [SIMPL-31420 - Governance Authority deletes onboarding requests](../../../L1-SIMPL-31419/L2-SIMPL-31420/README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31019 - \[UI\] Governance authority deletes an onboarding request](Story-SIMPL-31019/README.md) (Story)
- 🔗 [SIMPL-31514 - \[API\] Governance authority deletes an onboarding request](Story-SIMPL-31514/README.md) (Story)
- 🔗 [SIMPL-32181 - \[IMPROVEMENT\] Governance Authority tracks onboarding requests status changes via business logs](Story-SIMPL-32181/README.md) (Story)

