<!--
key: SIMPL-5691
type: Story
summary: "[API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding procedure template"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2227]
created: 2024-10-04
updated: 2026-12-01
-->

# SIMPL-5691 - [API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding procedure template

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1679](../../README.md) (L2) › [SIMPL-2227](../README.md) (Epic) › SIMPL-5691 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier 2 authorization manager* (T2IAA_M) role in the Dataspace Governance Authority

**I want to**

set the expiration timeframe of an Onboarding procedure template giving a default value for each participant type for participants to react to requests regarding the onboarding requests. After the time expires the onboarding request will be rejected.

This action is performed via the CRUD interface realized in the SIMPL-5114

**So that**

I can manage the Onboarding procedure template expiration timeframe

**Acceptance Criteria:**

1. **Given that the user is logged in with the T2IAA_M role, and the API endpoint for retrieving an onboarding procedure template by ID is available, when the user sends a GET request to /onboardingProcedureTemplates/{onboardingProcedureTemplateId} with the required ID, then the response status code is 200 OK, and the response body contains the onboarding procedure template's details.**
2. **Given that the user is logged in with the T2IAA_M role, and the API endpoint for updating an onboarding procedure template is available, when the user sends a PUT request to /onboardingProcedureTemplates/{onboardingProcedureTemplateId} with the required payload, then the response status code is 200 OK, and the response body contains the updated onboarding procedure template’s details.**
3. **Given that the user is logged in with the T2IAA_M role, and the API endpoint for deleting an onboarding procedure template is available, and there are no related entities in “Validation rule”, “Document template”, “Identity attribute”, or “Onboarding requests”, when the user sends a DELETE request to /onboardingProcedureTemplates/{onboardingProcedureTemplateId}, then the response status code is 204 No Content, and the specified onboarding procedure template is removed.**
4. **Given that the user is logged in with the T2IAA_M role, and the API endpoint for creating an onboarding procedure template is available, when the user sends a POST request to /onboardingProcedureTemplates with the required parameters, then the response status code is 201 Created, and the response body contains the newly created onboarding procedure template's details.**
5. **Given that the user is logged in with the T2IAA_M role, and the API endpoint for retrieving all onboarding procedure templates is available,**\
    **When the user sends a GET request to /onboardingProcedureTemplates,**\
    **Then the response status code is 200 OK, and the response body contains a list of all onboarding procedure templates with their respective onboardingProcedureTemplateId.**
6. **Given that the user is logged in without the T2IAA_M role, when the user attempts to send any request (GET, POST, PUT, or DELETE) to /onboardingProcedureTemplates endpoints, then the response status code is 403 Forbidden, and the response body contains an error message indicating insufficient permissions.**
7. **Given that the user is logged in with the T2IAA_M role, and the onboarding procedure template has related entities in “Validation rule”, “Document template”, “Identity attribute”, or “Onboarding requests”, when the user sends a DELETE request to /onboardingProcedureTemplates/{onboardingProcedureTemplateId}, then the response status code is 409 Conflict, and the onboarding procedure template is not removed.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2227 - Rejecting onboarding request – setting an expiration timeframe](../README.md) (Epic)

