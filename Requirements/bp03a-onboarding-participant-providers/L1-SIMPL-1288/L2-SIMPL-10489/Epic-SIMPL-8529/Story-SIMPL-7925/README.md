<!--
key: SIMPL-7925
type: Story
summary: "[API] Governance Authority views document validation status for content check rules"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
parents: [SIMPL-8529]
created: 2024-11-28
updated: 2026-12-01
-->

# SIMPL-7925 - [API] Governance Authority views document validation status for content check rules

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-8529](../README.md) (Epic) › SIMPL-7925 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)*

**I want to**

Via API, be able to obtain the status of the execution of all CONTENT CHECK rules linked to the onboarding request documents

**So that**

in every stage of the onboarding request, I can have an overview of the rule evaluation status for each document

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the NOTARY role, and an onboarding request exists and a content check rule has been defined for one of its documents **WHEN** GET  /onboardingRequests/{id}/documents **THEN** I should obtain a 200 OK response and the body contains the document and the document object contains an OnboardingValidationRuleExecution (see the [OpenAPI Specification](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/develop/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L2667-2737)) containing the name, the description and the status of the rule execution
2. **GIVEN** that I am logged in with the NOTARY role, and the onboarding request is IN PROGRESS and the onboarding request has not been submitted to the governance authority and a content check rule has been defined for one of its documents **WHEN** GET  /onboardingRequests/{id}/documents **THEN** I should obtain a 200 OK response and the body contains the document without content and the document object contains OnboardingValidationRuleExecution (see the [OpenAPI Specification](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/develop/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L2667-2737)) whose status is set to NOT_EXECUTED
3. **GIVEN** that I am logged in with the NOTARY role, and an applicant has submitted their onboarding request and a content check rule has been defined for one of its documents and the rule evaluator is running **WHEN** GET  /onboardingRequests/{id}/documents **THEN** I should obtain a 200 OK response and the body contains the document and the document object contains OnboardingValidationRuleExecution (see the [OpenAPI Specification](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/develop/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L2667-2737)) whose status is set to IN_PROGRESS
4. **GIVEN** that I am logged in with the NOTARY role, and an applicant has submitted their onboarding request, and a content check rule has been defined for one of its documents and the rule evaluator has finished the evaluation successfully **WHEN** GET  /onboardingRequests/{id}/documents **THEN** I should obtain a 200 OK response and the body contains the document and the document object contains OnboardingValidationRuleExecution (see the [OpenAPI Specification](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/develop/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L2667-2737)) whose status is set to SUCCESS
5. **GIVEN** that I am logged in with the NOTARY role, and an applicant has submitted their onboarding request, and a content check rule has been defined for one of its documents and the rule evaluator has failed due to unexpected technical reasons by the external validation service **WHEN** GET  /onboardingRequests/{id}/documents **THEN** I should obtain a 200 OK response and the body contains the document and the document object contains OnboardingValidationRuleExecution (see the [OpenAPI Specification](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/develop/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L2667-2737)) whose status is set to ERROR
6. **GIVEN** that I am logged in with the NOTARY role, and an applicant has submitted their onboarding request, and a content check rule has been defined for one of its documents and the rule evaluator has failed due validation 400 error returned by the external validation service **WHEN** GET  /onboardingRequests/{id}/documents **THEN** I should obtain a 200 OK response and the body contains the document and the document object contains OnboardingValidationRuleExecution (see the [OpenAPI Specification](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/develop/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L2667-2737)) whose status is set to REJECTED and that contains the details about the reason of the rejection (returned by the external validation service)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8529 - Governance Authority checks the outcome of rules execution for an onboarding request](../README.md) (Epic)

