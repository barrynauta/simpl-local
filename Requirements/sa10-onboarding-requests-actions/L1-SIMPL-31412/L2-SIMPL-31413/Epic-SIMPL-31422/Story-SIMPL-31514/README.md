<!--
key: SIMPL-31514
type: Story
summary: "[API] Governance authority deletes an onboarding request"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31422]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31514 - [API] Governance authority deletes an onboarding request

> **Trace:** [SA10 · SIMPL-31414](../../../../README.md) (L0) › [SIMPL-31412](../../../README.md) (L1) › [SIMPL-31413](../../README.md) (L2) › [SIMPL-31422](../README.md) (Epic) › SIMPL-31514 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with the Tier 2 authorisation operator role (NOTARY)

**I want to**

via API, delete an onboarding request that is in APPROVED or REJECTED status

**so that**

I can remove onboarding requests that are no longer needed from the Governance Authority system, without affecting participants already onboarded in the dataspace.

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the NOTARY role\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **AND** the target requestId does exist in the system\
    **AND** the status is 'APPROVED'\
    **THEN** I receive a 204 No Content response\
    **AND** the onboarding request, its comments, the rule execution results, and its associated documents are deleted\
    **AND** the participant linked to the onboarding request remains active in the dataspace without reference to the deleted request
2. **GIVEN** I am an authenticated user with the NOTARY role\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **AND** the target requestId does exist in the system\
    **AND** the status is 'REJECTED'\
    **THEN** I receive a 204 No Content response\
    **AND** the onboarding request and its associated documents are deleted
3. **GIVEN** I am an authenticated user with the NOTARY role\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **AND** the target requestId does exist in the system\
    **AND** the status is neither 'APPROVED' nor 'REJECTED'\
    **THEN** I receive a 409 Conflict response\
    **AND** the onboarding request is not deleted
4. **GIVEN** I am an authenticated user with the NOTARY role\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **AND** the target requestId does not exist in the system\
    **THEN** I receive a 404 Not Found response
5. **GIVEN** I am an authenticated user without the NOTARY role\
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **THEN** I receive a 403 Forbidden response\
    **AND** the onboarding request is not deleted
6. **GIVEN** I am not authenticated \
    **WHEN** I invoke DELETE v1/onboardingRequests/{onboardingRequestId}\
    **THEN** I receive a 401 Unauthorized response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31422 - Governance Authority deletes onboarding requests](../README.md) (Epic)

