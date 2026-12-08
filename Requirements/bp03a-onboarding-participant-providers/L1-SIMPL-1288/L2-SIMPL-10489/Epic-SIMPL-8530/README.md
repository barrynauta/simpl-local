<!--
key: SIMPL-8530
type: Epic
summary: Participant checks the outcome of rules execution for its onboarding requests
status: Defined
priority: Low
epic_name: Participant checks the outcome of rules execution for its onboarding requests
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
parents: [SIMPL-10489]
children: [SIMPL-6365, SIMPL-8225, SIMPL-10966, SIMPL-10967, SIMPL-10978, SIMPL-10979, SIMPL-20255]
created: 2024-12-12
updated: 2026-12-01
-->

# SIMPL-8530 - Participant checks the outcome of rules execution for its onboarding requests

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1288](../../README.md) (L1) › [SIMPL-10489](../README.md) (L2) › SIMPL-8530 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Participant checks the outcome of rules execution for its onboarding requests**

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant

**I want to**

be able to see the outcome of the automated validation rule execution on my onboarding requests

**So that**

the information helps me to understand if further actions have to be addressed on the onboarding request

**Acceptance Criteria**

1. **GIVEN** that I have submitted my onboarding request with validation rules defined and rule evaluation is running **WHEN** I open the page showing the onboarding request **THEN** I should see that the onboarding request is in EVALUATING status and no actions can be taken until rule evaluation completes
2. **GIVEN** that the onboarding request rule evaluation has been completed and all rules have been executed successfully, **WHEN** I open the onboarding request, **THEN** I should see a list of executed rules for each document along with their successful status.
3. **GIVEN** that the onboarding request rule evaluation has been completed and some rules have resulted in an unexpected technical error, **WHEN** I open the page displaying the onboarding request, **THEN** I should see an indication that some rules have been completed with an error.
4. **GIVEN** that the onboarding request rule evaluation has been completed and some rules have resulted in a validation error, **WHEN** I open the page displaying the onboarding request, **THEN** I should see an indication that some rules have been completed with a validation error and see the details about the validation error.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10489 - Onboarding request automated validation](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-6365 - \[API\] Applicant views document content validation status for content check rules](Story-SIMPL-6365/README.md) (Story)
- 🔗 [SIMPL-8225 - \[UI\] Applicant views document content validation status for content check rules](Story-SIMPL-8225/README.md) (Story)
- 🔗 [SIMPL-10966 - \[API\] Applicant views document content validation status for presence check rules](Story-SIMPL-10966/README.md) (Story)
- 🔗 [SIMPL-10967 - \[API\] Applicant views document content validation status for composite rules](Story-SIMPL-10967/README.md) (Story)
- 🔗 [SIMPL-10978 - \[UI\] Applicant views document content validation status for presence check rules](Story-SIMPL-10978/README.md) (Story)
- 🔗 [SIMPL-10979 - \[UI\] Applicant views document content validation status for composite rules](Story-SIMPL-10979/README.md) (Story)
- 🔗 [SIMPL-20255 - \[UI\] Applicant views validation status for eIDAS rules](Story-SIMPL-20255/README.md) (Story)

