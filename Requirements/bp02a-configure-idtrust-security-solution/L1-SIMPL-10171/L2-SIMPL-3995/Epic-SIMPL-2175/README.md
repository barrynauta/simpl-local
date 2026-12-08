<!--
key: SIMPL-2175
type: Epic
summary: Onboarding Process Governance Framework - resources/documents
status: In Progress
priority: Low
epic_name: Onboarding Process Governance Framework - resources/documents
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-3995]
children: [SIMPL-246, SIMPL-255, SIMPL-4746, SIMPL-4747, SIMPL-5114, SIMPL-5115, SIMPL-8410, SIMPL-8887, SIMPL-18234, SIMPL-18235, SIMPL-20517, SIMPL-20532, SIMPL-22405]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2175 - Onboarding Process Governance Framework - resources/documents

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-10171](../../README.md) (L1) › [SIMPL-3995](../README.md) (L2) › SIMPL-2175 (Epic)
>
> **Epic**
>
> Epic Name: **Onboarding Process Governance Framework - resources/documents**

<!-- field: description -->
## Description

**As a**

dataspace governance authority,

**I want**

a UI or an API, to define resources/documentation that an applicant dataspace participant can provide to start the onboarding procedure,

**so that**

those resources/documentation needed by the onboarding process are clearly defined.

**Acceptance Criteria**

- **Given a Dataspace Governance Authority user with the appropriate role, when they create a new onboarding procedure template, then they can specify required documents/resources per participant type, and the template is saved successfully.**
- **Given a Dataspace Governance Authority user with the appropriate role, when they create a new onboarding procedure template documents/resources, then they can specify if the document/resource is mandatory or not**\*\*
- **Given an authorized user in the Dataspace Governance Authority, when they access the onboarding procedure templates summary page, then they see a list of all templates with relevant metadata and can navigate to manage them.**
- **Given an API client with the correct permissions, when they request the list of supported mime types, then the API returns a structured response containing all allowed mime types.**
- **Given an authorized API client, when they create, update, retrieve, or delete an onboarding procedure template, then the API enforces proper validation and executes the request successfully.**
- **Given a user without the required role, when they attempt to access the onboarding administration dashboard, then they receive an "Access Denied" message and are prevented from proceeding.**
- **Given a user with the required role, when they access the onboarding administration dashboard, then they can view and manage onboarding procedure templates and related configurations.**
- **Given a valid request to manage an onboarding procedure template, when an API request is made to create, modify, or delete a template, then the system correctly validates, processes, and persists the changes.**
- **Given an API call to retrieve available mime types, when the request is processed, then the API returns all supported file formats for onboarding documents.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-3995 - Define the onboarding process documentation](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-246 - \[UI\] Onboarding administration dashboard - access granted](Story-SIMPL-246/README.md) (Story)
- 🔗 [SIMPL-255 - \[UI\] Onboarding administration dashboard - access denied](Story-SIMPL-255/README.md) (Story)
- 🔗 [SIMPL-4746 - \[UI\] Dataspace Governance Authority onboarding procedure templates summary page](Story-SIMPL-4746/README.md) (Story)
- 🔗 [SIMPL-4747 - \[UI\] Dataspace Governance Authority creates an onboarding procedure template for a given partipant type](Story-SIMPL-4747/README.md) (Story)
- 🔗 [SIMPL-5114 - \[API\] Management API for Onboarding procedure template](Story-SIMPL-5114/README.md) (Story)
- 🔗 [SIMPL-5115 - \[API\] Management API for mime types](Story-SIMPL-5115/README.md) (Story)
- 🔗 [SIMPL-8410 - \[API\] Add the "name" attribute to document templates](Story-SIMPL-8410/README.md) (Story)
- 🔗 [SIMPL-8887 - \[UI\] Add the "name" attribute to document templates](Story-SIMPL-8887/README.md) (Story)
- 🔗 [SIMPL-18234 - \[UI\] \[IMPROVEMENT\] Governance Authority fills application instructions on an onboarding procedure template](Story-SIMPL-18234/README.md) (Story)
- 🔗 [SIMPL-18235 - \[API\] \[IMPROVEMENT\] Governance Authority fills application instructions on an onboarding procedure template](Story-SIMPL-18235/README.md) (Story)
- 🔗 [SIMPL-20517 - \[UI\]\[IMPROVEMENT\] Governance Authority Manages document template types on onboarding procedure templates](Story-SIMPL-20517/README.md) (Story)
- 🔗 [SIMPL-20532 - \[API\]\[IMPROVEMENT\] Governance Authority Manages different document template types on onboarding procedure templates](Story-SIMPL-20532/README.md) (Story)
- 🔗 [SIMPL-22405 - \[API\]\[IMPROVEMENT\] Dataspace Governance Authority updates onboarding expirationTimeframe and credentialId](Story-SIMPL-22405/README.md) (Story)

