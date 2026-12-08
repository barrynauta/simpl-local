<!--
key: SIMPL-5488
type: Story
summary: "[API] Applicant dataspace participant submits the credentials creation"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-32450]
created: 2024-10-01
updated: 2026-12-01
-->

# SIMPL-5488 - [API] Applicant dataspace participant submits the credentials creation

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-32450](../README.md) (Epic) › SIMPL-5488 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for an onboarded participant logged in to the Public Dataspace Onboarding Site (APPLICANT) with a previously generated CSR (\[REDACTED\])

**I want to**

via an API, submit the CSR

**So that**

I can receive the credentials and join the agent in the dataspace

**Acceptance Criteria:**

1. **Given that the user is logged in and authorized with access to the Public Dataspace Onboarding Site, when the user sends a PUT request to /participants/{participantId}/csr with a valid CSR in PEM format and a reference to a participant identifier, the response status code is 201 Created, and the response body contains the information contained in the uploded CSR.**
2. **Given that the user is submitting a request for credential creation, the CSR provided in the request body must be in PEM-encoded format. If the CSR is not properly formatted (e.g., incomplete or not in PEM format), the response status code is 400 Bad Request.**
3. **Given that the user includes an onboarding request identifier in the API call, the system must verify that the onboarding request is:**
    1.     **Approved.**
    2.     **Belongs to the user making the API call.**
4. **Given that the user submits a valid CSR and participant identifier that belongs to the applicant user, then the system process the CSR and store it, related to the approved participant.**
5. **If the onboarding request is not approved or does not belong to the user, the response status code is 401 Unauthorized.**
6. **Given that the participant identifier is invalid or non-existent, when the user submits a PUT request with the identifier, the response status code is 404 Not Found.`*`**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32450 - Approved participant applicant submits credentials creation request](../README.md) (Epic)

