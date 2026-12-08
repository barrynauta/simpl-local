<!--
key: SIMPL-25167
type: Story
summary: "[UI][Integration] Integrate UI with Backend to copy a Deployment Script"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Major Release Q2-2026]
parents: [SIMPL-24428]
created: 2026-03-16
updated: 2026-12-01
-->

# SIMPL-25167 - [UI][Integration] Integrate UI with Backend to copy a Deployment Script

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-24782](../../../README.md) (L1) › [SIMPL-24783](../../README.md) (L2) › [SIMPL-24428](../README.md) (Epic) › SIMPL-25167 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want to** have a "Copy" option for my existing Deployment Scripts,

**So that** I can quickly create new variations of a configuration without filling out the entire form from scratch.

**Acceptance Criteria - Positive Scenarios**

**AC1 – Successful Deployment Script Duplication**

**Given** I am an authenticated Infrastructure Provider user

**And** I have the INFRA_ADMIN role

**And** I am on the Deployment Script list view

**When** I click the "Copy" menu for a specific script by accessing the "..." feature

**Then** the system must send a request to `POST /scripts/{deploymentScriptId}/copy`

**And** receive a `200 OK` (or `201 Created`) response

**And** update the Deployment Script List with the newly duplicated script

**And** display a success notification: "Deployment Script copied successfully."

**Acceptance Criteria – Negative Scenarios**

**AC2 – Unauthenticated Access**

**Given** I am not authenticated

**When** I try to open the "Deployment Script Management" page

**Then** the UI must redirect me to the login page.

**AC3 – Unauthorised Access**

**Given** I am authenticated

**And** I do not have the INFRA_ADMIN role

**When** I try to open the  "Deployment Script Management" page

**Then** the following message will be presented "You are not authorised to access this resource."

**And** I can't open it.

**AC4 – Internal Server Error**

**Given** I am an authenticated Infrastructure Provider user

**And** I have the INFRA_ADMIN role

**When** I click "Copy" and an unexpected server-side error occurs

**Then** the system must display an error response to the user.

**Technical Details**

- UI must map to `POST /scripts/{deploymentScriptId}/copy` and refresh the table.
- Use optimistic UI updates only after receiving a success response.
- Error handling to align with Problem type definitions in the OpenAPI specification for each endpoint.

**Dependencies**

- **OpenAPI Spec:** \[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]
- **Backend Endpoint:** `POST /scripts/{deploymentScriptId}/copy`

---

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24428 - A Provider updates a selected deployment script](../README.md) (Epic)

