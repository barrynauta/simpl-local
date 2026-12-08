<!--
key: SIMPL-5190
type: Story
summary: "[API] Dataspace Governance Authority requests additional documents for an onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2205]
created: 2024-09-24
updated: 2026-12-01
-->

# SIMPL-5190 - [API] Dataspace Governance Authority requests additional documents for an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2205](../README.md) (Epic) › SIMPL-5190 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the Tier2 authorization operator role

**I want to**

via an API, request additional documents for a not yet approved or rejected onboarding request (Onboarding request - SIMPL - Confluence (t-systems.net))

**So that**

I can request additional documentation for the onboarding request

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user with the NOTARY role, when I request additional documents for an onboarding request via the API, I should be able to send a POST request to the \`/onboarding-request/{id}/document\` endpoint with a valid payload, and if the payload is empty or null, I should receive an error response (400 Bad Request) with a message indicating that the payload is required.**
2. **Given that I am a dataspace governance authority user with the NOTARY role, when I request additional documents for an onboarding request via the API, and that I send a request to the \`/onboarding-request/{id}/document\` endpoint with a payload that is not a valid JSON object, I should receive an error response (400 Bad Request) with a message indicating that the payload is malformed.**
3. **Given that I am a dataspace governance authority user with the NOTARY role, when I request additional documents for an onboarding request via the API, and that I send a request to the \`/onboarding-request/{id}/document\` endpoint with a document request object, for each document requested, I should be able to specify the expected mime type of the document (following RFC6838) and a description to explain the purpose of the requested document.**
4. **Given that I am a dataspace governance authority user with the NOTARY role, when I request additional documents for an onboarding request via the API, and that I send a request to the \`/onboarding-request/{id}/document\` endpoint with a document request object that is missing the \`mimeType\` field, I should receive an error response (400 Bad Request) with a message indicating that the \`mimeType\` field is required.**
5. **Given that I am a dataspace governance authority user with the NOTARY role, when I request additional documents for an onboarding request via the API, and that I send a request to the \`/onboarding-request/{id}/document\` endpoint with a document request object that is missing the \`description\` field, I should receive an error response (400 Bad Request) with a message indicating that the \`description\` field is required.**
6. **Given that I am a dataspace governance authority user with the NOTARY role, when I request additional documents for an onboarding request via the API, and that I send a request to the \`/onboarding-request/{id}/document\` endpoint with a document request object that has an invalid \`mimeType\` value (not following RFC6838), I should receive an error response (400 Bad Request) with a message indicating that the \`mimeType\` value is invalid.**
7. **Given that I am a dataspace governance authority user with the NOTARY role, when I request additional documents for an onboarding request via the API, and that I successfully send a request to the \`/onboarding-request/{id}/document\` endpoint to request additional documents for an onboarding request, when I retrieve the onboarding request information, I should see the newly requested document listed among the documents of the onboarding request.**
8. **Given that I am a dataspace governance authority user with the NOTARY role, when I request additional documents for an onboarding request via the API, and that the system cannot resolve the document template referenced in the request to a valid document template entity, I should receive an error response (404 Not Found) with a message indicating that the document template cannot be found.**
9. **Given that I am a dataspace governance authority user with the NOTARY role, when I request additional documents for an onboarding request via the API, and that an unexpected error occurs while processing the request to request additional documents for an onboarding request, I should receive an error response (500 Internal Server Error) with a message indicating that an unexpected error occurred.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests](../README.md) (Epic)

