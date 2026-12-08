<!--
key: SIMPL-20457
type: Story
summary: "[UI Improvement] Validate Cloud Environment name field"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [Infrastructure Management]
parents: [SIMPL-2505]
created: 2025-11-06
updated: 2026-12-01
-->

# SIMPL-20457 - [UI Improvement] Validate Cloud Environment name field

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-20457 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Context:**

After fixing the bug SIMPL-20223, when the user is accessing the Cloud Environment form to create a new Cloud Environment the UI allows the introduction of a non RFC 1123 in the "Cloud Environment name field". After sending the data to the backend it is validated and the UI shows an error. This can be enhanced with a validation on the UI avoiding unnecessary process from the backend side.

**As an** Infrastructure Provider

**I want to** use a graphical user interface with RFC 1123 validation

**So that** I can ensure that the name of my Cloud Environment is compliant with the standard

**Acceptance Criteria – Positive Scenarios**

**AC1 – Creation of a Cloud Environment**

**Given** I am an authenticated Infrastructure Provider user

**And** I am on the "Add Cloud Environment " dialog

**And** I insert the name of the new Cloud Environment

**And** the name is compliant with RFC 1123

**Then** the system does not show any error

**And** I can proceed to the other fields of the form

**AC2 – Editing a Cloud Environment**

**Given** I am an authenticated Infrastructure Provider user

**And** I am on the "Cloud Environment List " modal

**And** I select a specific Cloud Environment to edit

**And** the form is displayed with all the selected Cloud Environment's data

**And** I change the name of the new Cloud Environment

**And** the name is compliant with RFC 1123

**Then** the system does not show any error

**And** I can proceed to the other fields of the form

**Acceptance Criteria – Negative Scenarios**

**AC1 – Invalid name when creating a Cloud Environment**

**Given** I am an authenticated Infrastructure Provider user

**And** I am on the "Add Cloud Environment " dialog

**And** I insert the name of the new Cloud Environment

**And** the name is not compliant with RFC 1123

**Then** the system displays an error

**AC2 – Invalid name when editing a Cloud Environment**

**Given** I am an authenticated Infrastructure Provider user

**And** I am on the "Cloud Environment List " modal

**And** I select a specific Cloud Environment to edit

**And** the form is displayed with all the selected Cloud Environment's data

**And** I change the name of the new Cloud Environment

**And** the name is not compliant with RFC 1123

**Then** the system displays an error

—

**Technical Details**

- RFC 1123: \[https://www.rfc-editor.org/rfc/rfc1123\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

