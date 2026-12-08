<!--
key: SIMPL-6270
type: Story
summary: "[API] Governance Authority requests a revision of the onboarding request to the Applicant"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2205]
created: 2024-10-16
updated: 2026-12-01
-->

# SIMPL-6270 - [API] Governance Authority requests a revision of the onboarding request to the Applicant

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2205](../README.md) (Epic) › SIMPL-6270 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role viewing the information page of a specific onboarding request with status IN REVIEW

**I want to**

via an API, be able to ask for a revision of the onboarding request after its submission and change the status of the onboarding request from IN REVIEW to IN PROGRESS according to the onboarding request state machine diagram

**So that**

Further actions can be addressed by the APPLICANT and if not, stale onboarding requests that require an action by the APPLICANT can permanently be closed after the expiration timeframe (SIMPL-6248)

**Acceptance Criteria**

1. **Given that the user is logged in with the NOTARY role, and the API endpoint for approving an onboarding request is available, when the user sends a POST request to /onboarding-request/{id}/request-revision for an onboarding request with the status IN REVIEW, the response status code is 200 OK, and the onboarding request is updated to the IN PROGRESS status.**
2. **Given that the user is logged in with the NOTARY role, and the API endpoint for approving an onboarding request is available, when the user sends a POST request to /onboarding-request/{id}/request-revision for an onboarding request with the status different from IN REVIEW, the response status code is 400 Bad Request with a message stating that the operation is not allowed.**
3. **Given that the user attempting to request information on the onboarding request is not assigned the NOTARY role, when they attempt to send a POST request to request information on the onboarding request, the response status code is 401 Unauthorized.**
4. **Given that the onboarding request had already been approved or rejected, when the user sends a POST request to /onboarding-request/{id}/request-revision`*`**, the response status code is 400 Bad Request.\*
5. **Given that the specified onboarding request ID does not exist, when the user sends a POST request to /onboarding-request/{id}/request-revision, the response status code is 404 Not Found.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests](../README.md) (Epic)

