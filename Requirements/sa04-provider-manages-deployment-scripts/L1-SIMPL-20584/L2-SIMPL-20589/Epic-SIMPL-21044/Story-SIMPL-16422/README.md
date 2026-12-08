<!--
key: SIMPL-16422
type: Story
summary: "[API] Fetch Cloud-init Configurations for a VM Template - Backend"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
release: [Minor Release Q3-2025]
parents: [SIMPL-21044]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16422 - [API] Fetch Cloud-init Configurations for a VM Template - Backend

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20584](../../../README.md) (L1) › [SIMPL-20589](../../README.md) (L2) › [SIMPL-21044](../README.md) (Epic) › SIMPL-16422 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want to** retrieve the specific Cloud-init configurations attached to a VM Template

**So that** I can view the set of instructions that define that template's behaviour.

—

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successfully Fetch Configurations for a Template**

**Given** I am an authenticated Infrastructure Provider user

**And** a VM Template with a specific ID exists and has Cloud-init configurations (VM Configurations, policies, or post-provisioning) associated with it

**When** I request the Cloud-init configurations for that VM Template (GET {baseUrl}/components and use ?type "policy" OR "postProvisioning" OR "vmConfiguration")

**Then** System must return all Cloud-init configurations associated with that template

**And** return 200 HTTP ok response

**AC2 – Template Has No Configurations**

**Given** I am an authenticated Infrastructure Provider user

**And** a VM Template with a specific ID exists but has no Cloud-init configurations

**When** I request the configurations for that VM Template (GET {baseUrl}/components and use ?type "policy" OR "postProvisioning" OR "vmConfiguration")

**Then** the system must return a success response with an empty list.

**And** return 200 HTTP ok response

—

**Acceptance Criteria – Negative Scenarios**

**AC3 – VM Template Not Found**

**Given** I am an authenticated Infrastructure Provider user

**And** I have a request whose format is invalid for fetching Cloud-init configurations (different than what's specified on the OpenAPI Specs)

**When** I send the that request

**Then** the system must return an error message.

**And** return 400 HTTP bad request response

**AC4 – Internal error**

**Given** I am an authenticated Infrastructure Provider user

**When** I send a correctly formatted request to fetch Cloud-init configurations

**and** an unexpected server error occurs while processing the request

**Then** the system must return 500 Internal Server Error

**AC5 – Unauthorized Request**

**Given** I have a request to fetch the Cloud-init configurations through the API

**And** I do not have a valid token

**When** I send the request

**Then** the system must return 401 Unauthorized/token is missing or invalid response

—

**Technical Details**

- **Endpoints and Messages**: based on OpenAPI specs
- Filtering can be done:\
  GET /components?type\
  Examples: \
  GET /components?type=policy\
  GET /components?type=vmConfiguration\
  GET /components?type=postProvisioning

—

**Dependencies**

- **OpenAPI Spec**: \`\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]\`
- The \`vm_templates\` and \`vm_template_configurations\` database tables must exist and be accessible.

—

**References**

- This is the \`GET\` counterpart to the \`POST\` story: "\[API\] Add Cloud-init Configuration to a VM Template - Backend".

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-21044 - A Provider retrieves the details of an existing VM template](../README.md) (Epic)

