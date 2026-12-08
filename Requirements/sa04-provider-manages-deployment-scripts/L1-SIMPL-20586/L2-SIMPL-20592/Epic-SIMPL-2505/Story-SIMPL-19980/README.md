<!--
key: SIMPL-19980
type: Story
summary: "[API Implementation] Support Cloud Provisioning Template Creation"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-10-24
updated: 2026-12-01
-->

# SIMPL-19980 - [API Implementation] Support Cloud Provisioning Template Creation

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-19980 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** an Infrastructure Provider

**I want to** create a specific Cloud Provisioner Template

**So that** I can use it to configure my VM Templates for dynamic deployment of virtual machines on specific environments

**Acceptance Criteria – Positive Scenarios**

**AC1 – Successful creation of a Cloud Provisioner Template for IONOS**

**Given** I am an authenticated Infrastructure Provider user

**When** I send the request with the required components for the new Cloud Provisioner Template on IONOS

**Then** the system must store the new Cloud Provisioner Template with its components

**And** the system must return a success message (201 HTTP)

**AC2 – Successful creation of a Cloud Provisioner Template for OVH**

**Given** I am an authenticated Infrastructure Provider user

**When** I send the request with the required components for the new Cloud Provisioner Template on OVH

**Then** the system must store the new Cloud Provisioner Template with its components

**And** the system must return a success message (201 HTTP)

**Acceptance Criteria – Negative Scenarios**

**AC4 – Invalid payload for IONOS when creating a Cloud Provisioner Template**

**Given** a request for creating a Cloud Provisioner Template for IONOS is sent

**And** the defined payload is not correct

**And** I am an authenticated Infrastructure Provider user

**When** the API receives the request

**Then** the system must return 400 HTTP with invalid input message.

**AC5 – Invalid payload for OVH when creating a Cloud Provisioner Template**

**Given** a request for creating a Cloud Provisioner Template for OVH is sent

**And** the defined payload is not correct

**And** I am an authenticated Infrastructure Provider user

**When** the API receives the request

**Then** the system must return 400 HTTP with invalid input message.

**AC6 - Internal Server Error creating a VM Template**

**Given** a request for creating a Cloud Provisioner Template is sent

**And** I am an authenticated Infrastructure Provider user

**When** the API receives the request

**And** an unhandled or unexpected error occurs

**Then** the system must return 500 HTTP Internal Server Error with a traceable error message

**Technical Description**:

- Defined API endpoints that need implementations
- **Creating** a **Cloud Provisioner Template**: POST /cloudProvisionerTemplates/
- Constraint: The mandatories fields for the creation of a Cloud Provisioner Template for IONOS or OVH, are defined on the OpenAPI and must be followed for the implementation of this endpoint

**OpenAPI Spec**: \[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/main/openapi/infrastructure-provisioning-api.yaml?ref_type=heads\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

