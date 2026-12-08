<!--
key: SIMPL-5193
type: Story
summary: "[API] Applicant dataspace participant adds document"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2205]
created: 2024-09-24
updated: 2026-12-01
-->

# SIMPL-5193 - [API] Applicant dataspace participant adds document

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2205](../README.md) (Epic) › SIMPL-5193 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site with a not yet approved or rejected onboarding request

**I want to**

via an API, add the documents requested by the Governance Authority to my onboarding request

**So that**

I can fulfil the request from the Dataspace Governance Authority

**Acceptance Criteria:**

1. **Given that I am a user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site with a not yet approved or rejected onboarding request,**
2. **I should be able to send a POST request to the \`/onboarding-request/{id}/document\` endpoint with a valid payload to submit the documents related to an onboarding request.**
3. **Given that I send a request to the \`/onboarding-request/{id}/document\` endpoint with a payload that is not a valid JSON object, I should receive an error response (400 Bad Request) with a message indicating that the payload is malformed.**
4. **Given that I send a request to the \`/onboarding-request/{id}/document\` endpoint with a document object, for each document, I should be able to specify the \`mimeType\` field, and the \`content\` field, which is the actual document content to be uploaded.**
5. **Given that I send a request to the \`/onboarding-request/{id}/document\` endpoint with a document object that is missing the \`mimeType\` field, I should receive an error response (400 Bad Request) with a message indicating that the \`mimeType\` field is required.**
6. **Given that I send a request to the \`/onboarding-request/{id}/document\` endpoint with a document object that is missing the \`content\` field, I should receive an error response (400 Bad Request) with a message indicating that the \`content\` field is required.**
7. **Given that I send a request to the \`/onboarding-request/{id}/document\` endpoint with a document object that has an invalid \`mimeType\` value (not following RFC6838), I should receive an error response (400 Bad Request) with a message indicating that the \`mimeType\` value is invalid.**
8. **Given that I send a request to the \`/onboarding-request/{id}/document\` endpoint with a document object that has a \`content\` field that does not match the specified \`mimeType\` (e.g. uploading a PDF file with a \`mimeType\` of \`image/jpeg\`), I should receive an error response (400 Bad Request) with a message indicating that the document content does not match the specified mime type.**
9. **Given that I successfully send a request to the \`/onboarding-request/{id}/document\` endpoint to submit a document, when I retrieve the onboarding request information, I should see that the document has been added to the onboarding request.**
10. **Given that I send a request to the \`/onboarding-request/{id}/document\` endpoint to re-upload a document that has already been uploaded, I should be able to complete this action.**
11. **Given that I try to send a request to the \`/onboarding-request/{id}/document\` endpoint to submit a document for an onboarding request that is not related to my user, I should receive an error response (403 Forbidden) with a message indicating that I do not have permission to upload documents for this onboarding request.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests](../README.md) (Epic)

