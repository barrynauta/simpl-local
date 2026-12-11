<!--
key: SIMPL-8341
type: Epic
summary: A Consumer defines the resource destination address for resource sharing
status: Ready for Acceptance
priority: Low
epic_name: A Consumer defines the resource destination address for resource sharing
requirement_type: [Functional]
release: [Minor Release Q1-2025]
parents: [SIMPL-5396]
children: [SIMPL-10304, SIMPL-10305, SIMPL-12637, SIMPL-13541, SIMPL-13636]
created: 2024-12-06
updated: 2026-12-01
-->

# SIMPL-8341 - A Consumer defines the resource destination address for resource sharing

> **Trace:** [BP09A · SIMPL-10772](../../../README.md) (L0) › [SIMPL-5395](../../README.md) (L1) › [SIMPL-5396](../README.md) (L2) › SIMPL-8341 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer defines the resource destination address for resource sharing**

<!-- field: description -->
## Description

**As a** Consumer,

**I want to**, when initiating a resource transfer through API or UI, provide the Resource Destination based on the resource address template that is valid for the resource sharing method selected by the Provider,

**so that** I can get the resource at the destination of my choice, aligned with the sharing method of the Provider.

---

###### Acceptance Criteria:

      **1. Submission of Resource Destination with Transfer Request**

-
  - **Given** I am a consumer initiating a resource transfer request\
    **When** I provide a resource destination address using the template valid for the provider's resource sharing method\
    **Then** the resource destination must be validated against the expected format for that method

      **2. Validation and Error Feedback for Invalid Resource Destinations**

-
  - **Given** I provide a resource destination for a resource whose provider uses a specific resource sharing method\
    **When** the destination does not conform to the required format or expected template for that method\
    **Then** the resource destination is rejected, and a clear, descriptive error message is returned explaining the reason for the rejection

      **3. Visibility of Resource Sharing Method**

-
  - **Given** I am initiating a resource transfer\
    **When** I review the resource or transfer initiation details\
    **Then** I should be able to view the resource sharing method used by the provider, so I can determine the correct resource destination template to use

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-5396 - A Consumer submits a request for data consumption](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-10304 - \[API\] Extend the Contract Consumption API for Retrieving Available Resource Destination Templates (Consumer)](Story-SIMPL-10304/README.md) (Story)
- 🔗 [SIMPL-10305 - \[UI\] Viewing the Resource Destination Templates (Consumer)](Story-SIMPL-10305/README.md) (Story)
- 🔗 [SIMPL-12637 - \[API\] Resource Destination Address Validation Based on Resource Sharing Method and Consumer Template](Story-SIMPL-12637/README.md) (Story)
- 🔗 [SIMPL-13541 - \[UI\] Filling in and Submitting the Resource Destination Template (Consumer)](Story-SIMPL-13541/README.md) (Story)
- 🔗 [SIMPL-13636 - \[API\] Resource Destination Address Validation Upon Consumer Resource Transfer](Story-SIMPL-13636/README.md) (Story)

