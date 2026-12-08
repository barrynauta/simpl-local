<!--
key: SIMPL-19809
type: Story
summary: "[API] [IMPROVEMENT] Applicant reads application instructions on an onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2189]
created: 2025-10-21
updated: 2026-12-01
-->

# SIMPL-19809 - [API] [IMPROVEMENT] Applicant reads application instructions on an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1674](../../README.md) (L2) › [SIMPL-2189](../README.md) (Epic) › SIMPL-19809 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

This user story improves the GET /onboardingRequests/{onboardingRequestId} API of the onboarding application by adding a new field that helps the user to better understand the actions needed to operate on an onboarding request. It is an improvement of SIMPL-5236.

*Given the new eIDAS rule that is about to be introduced (see \[REDACTED\]) there is the need to help users to understand which documents to upload or which actions to take during their onboarding. This new field, aims to help the GA to outline these instructions and make them visibile to the applicants. This could also help the users to understand which documents need to be uploaded in complex scenario where composite rule structure is not immediately visible.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT)

**I want to**

via API, be able to retrieve the "application instructions" linked to the onboarding procedure template of my onboarding request

**So that**

I can read these instructions during the onboarding process and understand which documents to upload and which rules to follow.

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the *APPLICANT* role\
    **WHEN** I send a GET /onboardingRequests/{onboardingRequestsId} (see the [OpenAPI spec](https://code.europa.eu/simpl/simpl-open/development/iaa/onboarding/-/blob/v2.6.0/openapi/onboarding-v1.yaml?ref_type=tags#L776))\
    **AND** the onboarding instructions are filled in the related onboarding procedure template\
    **THEN** I want to receive a 200 ok response\
    **AND** the response contains a non-empty "applicationInstructions" field
2. **GIVEN** that I am logged in with the *APPLICANT* role\
    **WHEN** I send a GET /onboardingRequests/{onboardingRequestsId} (see the [OpenAPI spec](https://code.europa.eu/simpl/simpl-open/development/iaa/onboarding/-/blob/v2.6.0/openapi/onboarding-v1.yaml?ref_type=tags#L776))\
    **AND** the onboarding instructions are not filled in the related onboarding procedure template\
    **THEN** I want to receive a 200 ok response\
    **AND** the response doesn't contain the "applicationInstructions" field

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2189 - Applicant reviews onboarding request details](../README.md) (Epic)

