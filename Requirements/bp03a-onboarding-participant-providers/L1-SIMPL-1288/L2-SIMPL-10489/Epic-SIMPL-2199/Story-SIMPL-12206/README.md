<!--
key: SIMPL-12206
type: Story
summary: "[API] Background service aborting rule evaluation of onboarding request stuck in the EVALUATING state"
status: Ready for DG Acceptance
priority: Medium
impact_on: Business
to_integrate: "Yes"
parents: [SIMPL-2199]
created: 2025-04-09
updated: 2026-12-01
-->

# SIMPL-12206 - [API] Background service aborting rule evaluation of onboarding request stuck in the EVALUATING state

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-2199](../README.md) (Epic) › SIMPL-12206 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace governance authority

**I want to**

automatically and periodically detect onboarding requests that are blocked in the *EVALUATING* status due to an unexpected service shutdown that prevented the completion of the rule evaluation process, and change their status to IN REVIEW

**So that**

I can resume the onboarding request process, enabling reviewers to assess the request and, if necessary, retry the execution of any incomplete rules.

**Acceptance Criteria**\*\*

1. **GIVEN** that the onboarding application is running **WHEN** a runtime interval is configured **THEN** the background service runs periodically according to the configuration
2. Given that an onboarding request is in the *EVALUATING* state, **WHEN** the system detects that the request has remained in this state beyond the maximum configured timeframe, **THEN** the status of the onboarding request is updated to *IN REVIEW*, and any rules that did not complete are marked with the *ERROR* status
3. **GIVEN** that the background service starts according to the runtime interval **WHEN** it fails for a technical reason **THEN** the incomplete operations are rolled back **AND** the operation will be retried in the next iteration

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2199 - Evaluate validation rules upon applicant submission](../README.md) (Epic)

