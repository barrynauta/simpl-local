<!--
key: SIMPL-16171
type: Story
summary: "[API] Implement Template Copy: POST /templates/{templateId}/copy"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-07-30
updated: 2026-12-01
-->

# SIMPL-16171 - [API] Implement Template Copy: POST /templates/{templateId}/copy

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-16171 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Goal:**

Develop the \`POST /templates/{templateId}/copy\` API endpoint to allow Infrastructure Providers to create a new VM Template based on an existing one. This feature enables faster template creation and reuse of previously defined configurations.

**Context:**

Infrastructure Providers may want to replicate an existing template (including its linked configurations, policies, and post-provisioning elements) to make small changes or adapt for other use cases without starting from scratch.

—

**Technical Implementation Requirements:**

- Endpoint: \`POST /templates/{templateId}/copy\`
- Input:\
    - Path Parameter: \`templateId\` (ID of existing template to be copied)
- Output:\
    - Status 201 Created\
    - Response: New template object with new ID
- Business Logic:\
    - Load original template from DB by \`templateId\`\
    - Deep copy the template data (including fields like name, description, provisioner, hardware limits, OS list, etc)\
    - Append/prepend "Copy of" to the name if not provided in payload\
    - Do **not** carry over deployment status/history or IDs of any related deployments\
    - If components (like configurations, policies) are linked via references, preserve their linkage\
    - Save the new template entry to DB
- DB:\
    - New record inserted into \`template\` table\
    - Update \`creation_date\` and assign new ID
- Log: System should log the information related to this operation, for instance: the copy and from which original template

—

**AC – Positive Scenarios:**

Given a valid \`templateId\` for an existing template,

When a user sends a POST request to \`/templates/{templateId}/copy\`,

Then the system must create a new VM Template with a new ID and return it with status 201 Created.

Given that an optional name or description override is included in the request body,

When the template is copied,

Then the system must apply the overrides while copying the rest of the fields from the original.

—

**AC – Negative Scenarios:**

Given a non-existent \`templateId\`,

When a POST request is sent to copy the template,

Then the system must return 404 Not Found with a meaningful error message.

-Given a request is sent without a valid authentication token-

-When the API receives the request-

-Then the system must return 401 authentication error message.-

Given that a database error or internal failure occurs during the copy operation,

When the copy endpoint is called,

Then the system must return 500 Internal Server Error with a traceable error message.

—

References:

- OpenAPI: infrastructure-management.yaml > POST /templates/{templateId}/copy
- DB: template table
- Security: Apply same authorization checks as in POST /templates
- Note: Ensure that copied templates are eligible for immediate update/deployment via UI or trigger

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

