<!--
key: SIMPL-5152
type: Story
summary: "[API] Adding a comment to an onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2208]
created: 2024-09-23
updated: 2026-12-01
-->

# SIMPL-5152 - [API] Adding a comment to an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2208](../README.md) (Epic) › SIMPL-5152 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

a user responsible for onboarding an applicant dataspace participant or a dataspace governance authority user with the *Tier2 authorization operator* role

**I want to**

via an API, add a comment to an onboarding request (Onboarding request - SIMPL - Confluence (t-systems.net)) that is not yet approved or rejected

**So that**

I can leave communication regarding the onboarding request

**Acceptance Criteria:**

1. **Given that the user is authorized to add comments (either a user responsible for onboarding an applicant dataspace participant or a dataspace governance authority user with the NOTARY role), and the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with a valid onboarding request ID and a comment, then the response status code is 200 OK.**
2. **Given that the user is authorized to add comments, and the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with a valid onboarding request ID and a comment, then the comment is successfully added to the onboarding request and is visible on the onboarding request.**
3. **Given that the user is not authorized to add comments, and the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with a valid onboarding request ID and a comment, then the response status code is 403 Forbidden.**
4. **Given that the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with an invalid or non-existent onboarding request ID, then the response status code is 404 Not Found.**
5. **Given that the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with an empty or null comment, then the response status code is 400 Bad Request, and the response body includes an error message indicating that the comment is required.**
6. **Given that the user is authorized to add comments, and the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with a valid onboarding request ID and a comment, then:**
    1. **The timestamp of the comment is set to the current timestamp.**
    2. **The author of the comment is set to the username of the user who sent the PATCH request.**
    3. **The content of the comment is set to the comment provided in the request body.**
    4. **The comment is added to the onboarding request and is visible in the correct order (newest comment first).**
7. **Given that the user is a user responsible for onboarding an applicant dataspace participant, and the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment to add a comment to an onboarding request that is not their own, then the response status code is 403 Forbidden.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2208 - Dataspace governance authority and Applicant Participants make comment on onboarding request procedure - API](../README.md) (Epic)

