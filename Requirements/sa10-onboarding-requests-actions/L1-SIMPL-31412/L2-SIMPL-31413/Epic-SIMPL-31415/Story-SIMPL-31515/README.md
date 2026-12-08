<!--
key: SIMPL-31515
type: Story
summary: "[API] Applicant deletes an onboarding request"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31415]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31515 - [API] Applicant deletes an onboarding request

> **Trace:** [SA10 · SIMPL-31414](../../../../README.md) (L0) › [SIMPL-31412](../../../README.md) (L1) › [SIMPL-31413](../../README.md) (L2) › [SIMPL-31415](../README.md) (Epic) › SIMPL-31515 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority user with the Applicant role (APPLICANT)

**I want to**

via API, delete an onboarding request that I own, provided it is not in APPROVED or REJECTED status

**so that**

I can remove onboarding requests I no longer need, while ensuring requests that have already been decided remain unaffected.

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the APPLICANT role\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **AND** the target onboardingRequestId does exist in the system\
    **AND** the onboarding request belongs to me\
    **AND** the status is 'IN PROGRESS', 'IN REVIEW', or 'EVALUATING' (currently, these are the only statuses other than 'APPROVED' and 'REJECTED')\
    **THEN** I receive a 204 No Content response\
    **AND** the onboarding request, its comments, the rule execution results and its associated documents are deleted
2. **GIVEN** I am an authenticated user with the APPLICANT role\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **AND** the target onboardingRequestId does exist in the system\
    **AND** the onboarding request belongs to me\
    **AND** the status is 'APPROVED'\
    **THEN** I receive a 409 Conflict response\
    **AND** the onboarding request is not deleted
3. **GIVEN** I am an authenticated user with the APPLICANT role\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **AND** the target onboardingRequestId does exist in the system\
    **AND** the onboarding request belongs to me\
    **AND** the status is 'REJECTED'\
    **THEN** I receive a 409 Conflict response\
    **AND** the onboarding request is not deleted
4. **GIVEN** I am an authenticated user with the APPLICANT role\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **AND** the target onboardingRequestId does exist in the system\
    **AND** the onboarding request does not belong to me\
    **THEN** I receive a 403 Forbidden response\
    **AND** the onboarding request is not deleted
5. **GIVEN** I am an authenticated user with the APPLICANT role\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **AND** the target onboardingRequestId does not exist in the system\
    **THEN** I receive a 404 Not Found response
6. **GIVEN** I am an authenticated user without the APPLICANT role\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **THEN** I receive a 403 Forbidden response\
    **AND** the onboarding request is not deleted
7. **GIVEN** I am not authenticated\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **THEN** I receive a 401 Unauthorized response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31415 - Applicant deletes onboarding requests](../README.md) (Epic)

