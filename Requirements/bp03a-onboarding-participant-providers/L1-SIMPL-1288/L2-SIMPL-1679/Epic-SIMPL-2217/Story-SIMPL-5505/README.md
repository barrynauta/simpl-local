<!--
key: SIMPL-5505
type: Story
summary: "[API] Dataspace Governance Authority rejects an onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2217]
created: 2024-10-01
updated: 2026-12-01
-->

# SIMPL-5505 - [API] Dataspace Governance Authority rejects an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1679](../../README.md) (L2) › [SIMPL-2217](../README.md) (Epic) › SIMPL-5505 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role willing to reject an onboarding request not yet rejected

**I want to**

via an API, reject an onboarding request and provide a rejection cause

**So that**

the onboarding of the applicant dataspace participant is not permitted via the rejected onboarding request

**Acceptance Criteria:**

1. **Given that the user is logged in with the NOTARY role, and the API endpoint for rejecting an onboarding request is available, when the user sends a POST request to /onboarding-request/{id}/reject with the required rejection cause and the onboarding request has the status new, the response status code is 200 OK, and the onboarding request is updated to the rejected status with the rejection cause recorded.**
2. **Given that the user with the NOTARY role is rejecting an onboarding request, the rejection cause must be provided in the request body. If the rejection cause is missing, the response status code is 400 Bad Request.**
3. **Given that the user attempting to reject the onboarding request does not have the NOTARY role, when they send a POST request to reject the request, the response status code is 403 Forbidden.**
4. **Given that the onboarding request has already been rejected or approved, when the user sends a POST request to reject the request, the response status code is 400 Bad Request.**
5. **Given that the specified onboarding request ID does not exist, when the user sends a POST request to /onboarding-request/{id}/reject, the response status code is 404 Not Found.**
6. **Given that the onboarding request is rejected, no further changes can be made to its status. The response status code is 200 OK.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2217 - Rejecting onboarding request](../README.md) (Epic)

