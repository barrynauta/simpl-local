<!--
key: SIMPL-5123
type: Story
summary: "[API] Creating an onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2187]
created: 2024-09-23
updated: 2026-12-01
-->

# SIMPL-5123 - [API] Creating an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-2187](../README.md) (Epic) › SIMPL-5123 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant

**I want to**

via an API, creating an onboarding request (Onboarding request - SIMPL - Confluence (t-systems.net)) using the onboarding procedure template (Onboarding procedure template - SIMPL - Confluence (t-systems.net)). The selection of the onboarding procedure template is done by the participant type selected during the creation of the temporary credentials in the Dataspace Governance Authority

**So that**

I can launch the onboarding procedure for the applicant dataspace participant

**Acceptance Criteria:**

1. **Given that the user responsible for onboarding an applicant dataspace participant, and the API endpoint for creating an onboarding request is available, when the user sends a POST request to /onboarding-request with the related onboarding procedure template actualized with proper documents, then the response status code is 201 Created.**
2. -**Given that the user responsible for onboarding an applicant dataspace participant has selected a participant type during the creation of the temporary credentials, and the API endpoint for creating an onboarding request is available, when the user sends a POST request to /onboarding-request, and the request body is not including all the required documents specified by the onboarding procedure template for the selected participant type, then the response status code is 400 Bad Request and the response body includes an error message indicating the missing or incomplete documents.**-
3. **Given that the user responsible for onboarding an applicant dataspace participant, and the API endpoint for creating an onboarding request is available, when the user sends a POST request to /onboarding-request with the related onboarding procedure template actualized with proper documents, then the onboarding request is created in the database with the correct status and associated with the corresponding participant type and temporary credentials.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2187 - Onboarding process submission](../README.md) (Epic)

