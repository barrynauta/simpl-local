<!--
key: SIMPL-8529
type: Epic
summary: Governance Authority checks the outcome of rules execution for an onboarding request
status: Defined
priority: Low
epic_name: Governance Authority checks the outcome of rules execution for an onboarding request
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
components: [IAA]
parents: [SIMPL-10489]
children: [SIMPL-7925, SIMPL-8224, SIMPL-8502, SIMPL-10552, SIMPL-10553, SIMPL-10556, SIMPL-20258]
created: 2024-12-12
updated: 2026-12-01
-->

# SIMPL-8529 - Governance Authority checks the outcome of rules execution for an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1288](../../README.md) (L1) › [SIMPL-10489](../README.md) (L2) › SIMPL-8529 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Governance Authority checks the outcome of rules execution for an onboarding request**

<!-- field: description -->
## Description

**As A**

dataspace governance authority

**I want to**

view the outcome of the automated validation rule execution after an applicant's submission,

**So that**

I can gain an overview of the automatic document validation results and determine the appropriate actions to take.

**Acceptance Criteria**

1. **GIVEN** that an applicant has submitted their onboarding request with validation rules defined and rule evaluation is running **WHEN** I open the page showing the onboarding request **THEN** I should see that the onboarding request is in EVALUATING status and no actions can be taken until rule evaluation completes
2. **GIVEN** that the onboarding request rule evaluation has been completed and all rules have been executed successfully, **WHEN** I open the onboarding request, **THEN** I should see a list of executed rules for each document along with their successful status.
3. **GIVEN** that the onboarding request rule evaluation has been completed and some rules have resulted in a technical error, **WHEN** I open the page displaying the onboarding request, **THEN** I should see an indication that some rules have been completed with an error.
4. **GIVEN** that the onboarding request rule evaluation has been completed and some rules have resulted in a validation error, **WHEN** I open the page displaying the onboarding request, **THEN** I should see an indication that some rules have been completed with a validation error and see the details about the validation error.
5. **GIVEN** that the onboarding request rule evaluation has been completed and some rules have resulted in a technical error, **WHEN** I click the button to retry the rule evaluation **THEN** I should see that the onboarding request is back to EVALUATING status and no actions can be taken until rule evaluation completes`*`

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10489 - Onboarding request automated validation](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-7925 - \[API\] Governance Authority views document validation status for content check rules](Story-SIMPL-7925/README.md) (Story)
- 🔗 [SIMPL-8224 - \[UI\] Governance Authority views document validation status for content check rules](Story-SIMPL-8224/README.md) (Story)
- 🔗 [SIMPL-8502 - \[API\] Governance Authority views document content validation status for composite rules](Story-SIMPL-8502/README.md) (Story)
- 🔗 [SIMPL-10552 - \[API\] Governance Authority views document validation status for presence check rules](Story-SIMPL-10552/README.md) (Story)
- 🔗 [SIMPL-10553 - \[UI\] Governance Authority views document validation status for presence rules](Story-SIMPL-10553/README.md) (Story)
- 🔗 [SIMPL-10556 - \[UI\] Governance Authority views document validation status for composite rules](Story-SIMPL-10556/README.md) (Story)
- 🔗 [SIMPL-20258 - \[UI\] Governance authority views validation status for eIDAS rules](Story-SIMPL-20258/README.md) (Story)

