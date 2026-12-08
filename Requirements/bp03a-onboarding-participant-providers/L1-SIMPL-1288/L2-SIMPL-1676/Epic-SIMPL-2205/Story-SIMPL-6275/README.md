<!--
key: SIMPL-6275
type: Story
summary: "[API] Applicant submits onboarding request for review"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2205]
created: 2024-10-16
updated: 2026-12-01
-->

# SIMPL-6275 - [API] Applicant submits onboarding request for review

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2205](../README.md) (Epic) › SIMPL-6275 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request

**I want to**

via API, be able to submit the onboarding request for approval and change the status of an onboarding request from IN PROGRESS to IN REVIEW according to the onboarding request state machine diagram

**So that**

The NOTARY can review newly provided information and the onboarding process will be not deemed stale

**Acceptance Criteria**

1. **Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding (APPLICANT), and the onboarding request IS in state IN PROGRESS, and all mandatory documents have been uploaded, I should be able to send a POST request to the \`/onboarding-request/{id}/submit\` and receive an OK response with status 204 No Content and the onboarding status is updated to IN REVIEW**
2. **Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding (APPLICANT), and the onboarding request IS in state IN PROGRESS, and there are some mandatory documents that have not been uploaded, when the user sends a POST request to /onboarding-request/{id}/submit for an onboarding request in status IN PROGRESS, the response status code is 400 Bad Request and the body of the response contains an *error* field with value "Missing mandatory documents"**\*\*
3. **Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding (APPLICANT), and the API endpoint for submitting an onboarding request is available, when the user sends a POST request to /onboarding-request/{id}/submit for an onboarding request with the status +different+ from IN PROGRESS, the response status code is 400 Bad Request and the body of the response contains an *error* field with value "Operation not permitted"**
4. **Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding (APPLICANT), and the API endpoint for submit an onboarding request is available, and the onboarding request is in a status +different+ from IN PROGRESS, any attempt to add documents or comments should return a 400 Bad request error and the body of the response contains an *error* field with value "Operation Not Permitted"**
5. **Given that I am logged in to the Public Dataspace Onboarding Site without the APPLICANT ROLE, when I attempt to send a POST request to submit the request, the response status code is 403 Forbidden and the body of the response contains an *error* field with value "Operation not permitted"**\*\*
6. **Given that the onboarding request has already been approved or rejected, when the user sends a POST request to submit the request, the response status code is 400 Bad Request and the body of the response contains an *error* field with value "Operation not permitted"**\*\*
7. **Given that the specified onboarding request ID does not exist, when the user sends a POST request to /onboarding-request/{id}/submit, the response status code is 404 Not Found and the body of the response contains an *error* field with value "Onboarding request does not exist".**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests](../README.md) (Epic)

