<!--
key: SIMPL-8502
type: Story
summary: "[API] Governance Authority views document content validation status for composite rules"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-8529]
created: 2024-12-11
updated: 2026-12-01
-->

# SIMPL-8502 - [API] Governance Authority views document content validation status for composite rules

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-8529](../README.md) (Epic) › SIMPL-8502 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)*

**I want to**

Via API, be able to obtain the outcome of the execution of all COMPOSITE rules linked to the onboarding request documents

**So that**

in every stage of the onboarding request, I can have an overview of the rule evaluation status for each document

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the NOTARY role, and an onboarding request exists and a composite rule has been defined for one of its documents **WHEN** GET  /onboardingRequests/{id}/documents **THEN** I should obtain a 200 OK response and the body contains the document and the document object contains an OnboardingValidationRuleExecution containing the name, the description and the status of the rule execution
2. **GIVEN** that I am logged in with the NOTARY role, and the onboarding request is IN PROGRESS and the onboarding request has not been submitted to the governance authority and a composite rule has been defined for one of its documents **WHEN** GET  /onboardingRequests/{id}/documents **THEN** I should obtain a 200 OK response and the body contains the document without content and the document object contains OnboardingValidationRuleExecution whose status is set to NOT_EXECUTED
3. **GIVEN** that I am logged in with the NOTARY role, and an applicant has submitted their onboarding request and a composite rule has been defined for one of its documents and the rule evaluator is running **WHEN** GET  /onboardingRequests/{id}/documents **THEN** I should obtain a 200 OK response and the body contains the document and the document object contains OnboardingValidationRuleExecution whose status is set to IN_PROGRESS
4. **GIVEN** that I am logged in with the NOTARY role, and an applicant has submitted their onboarding request, and a composite rule has been defined for one of its documents and the rule evaluator has finished the evaluation and all the children rules of the composite rule have completed **WHEN** GET  /onboardingRequests/{id}/documents **THEN** I should obtain a 200 OK response and the body contains the document and the document object contains OnboardingValidationRuleExecution and the status has to be set to SUCCESS, REJECTED or ERROR according to the Composite Rule - Status Evaluation diagram in \[REDACTED\]

APIs for onboarding validation rules are defined in \[REDACTED\].

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8529 - Governance Authority checks the outcome of rules execution for an onboarding request](../README.md) (Epic)

