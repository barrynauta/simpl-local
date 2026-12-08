<!--
key: SIMPL-5504
type: Story
summary: "[API] Dataspace Governance Authority approves an onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2210]
created: 2024-10-01
updated: 2026-12-01
-->

# SIMPL-5504 - [API] Dataspace Governance Authority approves an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1677](../../README.md) (L2) › [SIMPL-2210](../README.md) (Epic) › SIMPL-5504 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role willing to approve an onboarding request not yet approved

**I want to**

via an API, approve an onboarding request

**So that**

the applicant participant is able to conclude the onboarding of his/her agent

**Acceptance Criteria:**

1. **Given that the user is logged in with the NOTARY role, and the API endpoint for approving an onboarding request is available, when the user sends a POST request to /onboarding-request/{id}/approve for an onboarding request with the status new, the response status code is 200 OK, and the onboarding request is updated to the approved status.**
2. **Given that the user attempting to approve the onboarding request is not assigned the NOTARY role, when they attempt to send a POST request to approve the request, the response status code is 403 Forbidden.**
3. **Given that the onboarding request had already been approved or rejected, when the user sends a POST request to approve the request, the response status code is 400 Bad Request.**
4. **Given that the specified onboarding request ID does not exist, when the user sends a POST request to /onboarding-request/{id}/approve, the response status code is 404 Not Found.**
5. **Given that the onboarding request is approved, no further changes can be made to its status. The response status code is 200 OK.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2210 - Approving onboarding request procedure - API](../README.md) (Epic)

