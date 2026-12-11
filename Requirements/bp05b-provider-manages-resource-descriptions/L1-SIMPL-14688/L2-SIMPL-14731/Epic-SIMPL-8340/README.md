<!--
key: SIMPL-8340
type: Epic
summary: A Provider defines the resource source address for resource sharing
status: Defined
priority: Low
epic_name: A Provider defines the resource source address for resource sharing
requirement_type: [Functional]
release: [Minor Release Q1-2025]
parents: [SIMPL-14731]
children: [SIMPL-10301, SIMPL-10562, SIMPL-12291, SIMPL-13565, SIMPL-13635, SIMPL-18360]
created: 2024-12-06
updated: 2026-12-01
-->

# SIMPL-8340 - A Provider defines the resource source address for resource sharing

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14731](../README.md) (L2) › SIMPL-8340 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider defines the resource source address for resource sharing**

<!-- field: description -->
## Description

**As** a Provider,

**I want to** provide via API or UI, as part of a resource description, the Resource Source based on the resource address template that is valid for the resource sharing method, which I use for sharing my resources,

**so that** the Resource Source is published with the resource description and provides information about the Resource Source required to support the automated resource sharing.

---

###### Acceptance Criteria:

      **1. Submission of Resource Address with Resource Description**

-
  - **Given** I am a provider user with permission to manage resource descriptions\
    **When** I include a resource address based on the resource sharing method in the resource description and submit it\
    **Then** the resource address is validated, and feedback is provided indicating whether it is valid

      **2. Submission with Invalid Resource Address**

-
  - **Given** I am a provider user with permission to manage resource descriptions\
    **When** I include an invalid resource address in the resource description and submit it\
    **Then** the submission is rejected, and a validation error message is displayed

      **3. Publication of Resource with Resource Address**

-
  - **Given** a resource description with a valid resource address has been submitted\
    **When** the submission is accepted\
    **Then** the resource description, including the resource address, becomes available in the catalogue

      **4. Accessing the Resource Address of a Published Resource**

-
  - **Given** I have access to retrieve published resource descriptions\
    **When** I retrieve a specific published resource\
    **Then** I can view the resource address details included in that resource description

      **5. Template Use Based on Resource Sharing Method**

-
  - **Given** I am creating a resource description\
    **When** I select a resource sharing method\
    **Then** I should be able to retrieve the corresponding resource address template that is valid for that method

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14731 - A Provider adds common metadata to a new Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-10301 - \[UI\] Viewing Resource Sharing Methods and Their Templates (Provider)](Story-SIMPL-10301/README.md) (Story)
- 🔗 [SIMPL-10562 - \[API\] Extend the SD Tooling API for Retrieving Available Resource Sharing Methods and Templates (Provider)](Story-SIMPL-10562/README.md) (Story)
- 🔗 [SIMPL-12291 - \[API\] Resource Source Address Validation Based on Resource Sharing Method and Provider Template](Story-SIMPL-12291/README.md) (Story)
- 🔗 [SIMPL-13565 - \[UI\] Selecting, Filling, and Submitting the Resource Source Template (Provider)](Story-SIMPL-13565/README.md) (Story)
- 🔗 [SIMPL-13635 - \[API\] Resource Source Address Validation Upon Provider Resource Submission](Story-SIMPL-13635/README.md) (Story)
- 🔗 [SIMPL-18360 - Create Resource Address Template for eDelivery](Story-SIMPL-18360/README.md) (Story)

