<!--
key: SIMPL-19444
type: Story
summary: "[API Implementation][Improvement] HTTP code 409 for business constraint violations"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-10-10
updated: 2026-12-01
-->

# SIMPL-19444 - [API Implementation][Improvement] HTTP code 409 for business constraint violations

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-19444 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Context**:

- As domain models get bigger we will have more constraints that can not only rely on a good API-Design.
- Example is the "delete template constraint":
  - a template is not allowed to be deleted if the template is somehow in use
  - Suggestions is to extend changing endpoints to include a HTTP 409/conflict for such violations
- This is directly derived from SIMPL-19212

**As an** Infrastructure Provider modeling and managing the infrastructure building blocks

**I want** to better distinguish between different error classes returned by the API—specifically general errors (e.g., 400 Bad Request) and business constraint violations (e.g., 409 Conflict) when I submit requests to create, update or trigger actions (with HTTP PUT or POST)

**So that** I can take appropriate, targeted actions to correct such errors in my requests.

**Acceptance Criteria – Positive Scenarios**

**AC – 409/Conflict defined and handled**

**Given** an authorised provisioner user attempts creating, updating, or triggering action (via PUT or POST) on infrastructure resources (like Templates or Cloud Environments)

When the user violates a defined business constraint (e.g., duplicate resource name, invalid state for an update)

**Then** the API returns 409 (Conflict) HTTP status code with the defined appropriate message

**And**  the conflict is logged with the defined appropriate message

**And** the API using component (for example the UI) can present the violation with the appropriate message

**Acceptance Criteria – Negative Scenarios**

Not applicable.

**Technical Details**

- In the OpenAPI spec the endpoints that may enforce such a constraint:
  - define 409/Conflict as response
- Candidate endpoints are also listed in SIMPL-19212
  - PUT /cloudEnvironments/{cloudEnvironmentId}
  - PUT /templates/{templateId}
  - POST /scripts/trigger
  - POST /cloudEnvironments
  - POST /templates
  - POST /templates/{templateId}/copy
  - POST /templates/{templateId}/trigger
  - POST /components

**Dependencies**

- **OpenAPI Spec:** \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`
- **Business rules mapping** (the XXXX API mapping pages): \[REDACTED\]\

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

