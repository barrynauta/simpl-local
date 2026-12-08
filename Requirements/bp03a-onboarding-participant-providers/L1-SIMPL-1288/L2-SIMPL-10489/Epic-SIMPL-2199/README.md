<!--
key: SIMPL-2199
type: Epic
summary: Evaluate validation rules upon applicant submission
status: Defined
priority: Low
epic_name: Evaluate validation rules upon applicant submission
requirement_type: [Functional]
parents: [SIMPL-10489]
children: [SIMPL-6362, SIMPL-7924, SIMPL-8226, SIMPL-10611, SIMPL-10820, SIMPL-10821, SIMPL-12206, SIMPL-20623]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2199 - Evaluate validation rules upon applicant submission

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1288](../../README.md) (L1) › [SIMPL-10489](../README.md) (L2) › SIMPL-2199 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Evaluate validation rules upon applicant submission**

<!-- field: description -->
## Description

**As a**

Dataspace governance authority,

**I want to**

I want to automatically identify onboarding requests that have associated validation rules, trigger the rule evaluation upon applicant submission or when a governance authority requests re-evaluation, store the evaluation result and change the status of the onboarding request according to the stored result

**So that**

Onboarding requests are evaluated according to rules I have predefined, limiting manual interventions

**Acceptance Criteria**

- **GIVEN I have defined some validation rules for a document in an onboarding request template WHEN an onboarding request linked to the template is submitted and the status changes to EVALUATING THEN the rules are evaluated and the result of the evaluation persisted**
- **GIVEN that rules are being evaluated for an onboarding request WHEN a required rule is rejected due to a validation failure THEN the onboarding request should go back to the IN PROGRESS state (see "Temporarily Reject" action in the Workflow diagram)**
- **GIVEN that rules are being evaluated for an onboarding request WHEN a non required rule is rejected due to a validation failure THEN the onboarding request should go to the IN REVIEW state (see "Evaluation Error" action in the Workflow diagram)**
- **GIVEN that rules are being evaluated for an onboarding request WHEN a non required rule evaluation fails due to a technical error THEN the onboarding request should go to the IN REVIEW state (see "Evaluation Error" action in the Workflow diagram)**
- **GIVEN that rules are being evaluated for an onboarding request WHEN all the rules execute successfully and no rules are flagged with the "auto-approve" flag THEN the onboarding request should go to the IN REVIEW state (see "Evaluation Succes" action in the Workflow diagram)**
- **GIVEN that rules are being evaluated for an onboarding request WHEN all the rules execute successfully and at least one rule is flagged with the "auto-approve" flag THEN the onboarding request should go to the APPROVED state (see "Automatically Approve" action in the Workflow diagram)**
- **GIVEN that some validation rules have failed due to technical error WHEN the onboarding request is in review THEN I want to request another validation to retry failed rules**
- **GIVEN I have defined a validation rule for a document in an onboarding request template AND the validation rule is disabled WHEN an onboarding request linked to the template is created THEN the disabled rule is not linked to the onboarding request document and will not be evaluated during automated document validation**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10489 - Onboarding request automated validation](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-6362 - \[API\] Governance Authority executes validation rules manually in case of Error](Story-SIMPL-6362/README.md) (Story)
- 🔗 [SIMPL-7924 - \[API\] Applicant submits onboarding request with validation rules for review](Story-SIMPL-7924/README.md) (Story)
- 🔗 [SIMPL-8226 - \[UI\] Governance Authority executes validation rules manually in case of Error](Story-SIMPL-8226/README.md) (Story)
- 🔗 [SIMPL-10611 - \[API\] Evaluate rule execution results to determine and update the onboarding request status](Story-SIMPL-10611/README.md) (Story)
- 🔗 [SIMPL-10820 - \[API\] Applicant re-submits onboarding request with validation rules for review](Story-SIMPL-10820/README.md) (Story)
- 🔗 [SIMPL-10821 - \[API\] Applicant submits onboarding request without validation rules for review](Story-SIMPL-10821/README.md) (Story)
- 🔗 [SIMPL-12206 - \[API\] Background service aborting rule evaluation of onboarding request stuck in the EVALUATING state](Story-SIMPL-12206/README.md) (Story)
- 🔗 [SIMPL-20623 - \[API\] Background service evaluates eIDAS rules](Story-SIMPL-20623/README.md) (Story)

