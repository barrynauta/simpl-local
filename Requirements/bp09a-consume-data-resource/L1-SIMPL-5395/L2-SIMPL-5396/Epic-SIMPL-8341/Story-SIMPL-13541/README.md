<!--
key: SIMPL-13541
type: Story
summary: "[UI] Filling in and Submitting the Resource Destination Template (Consumer)"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-8341]
created: 2025-05-22
updated: 2026-12-01
-->

# SIMPL-13541 - [UI] Filling in and Submitting the Resource Destination Template (Consumer)

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-5395](../../../README.md) (L1) › [SIMPL-5396](../../README.md) (L2) › [SIMPL-8341](../README.md) (Epic) › SIMPL-13541 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** a consumer initiating the resource transfer process,

**I want** to provide a resource destination valid for the sharing method selected by the provider,

**so that** I can ensure the resource will be made available through the appropriate destination.

**Acceptance Criteria**:

- **AC1 – Single Template Case:**\
  **Given** I am a consumer with an agreement with a provider to share a resource,\
  **And** the resource sharing method corresponds to **one** resource destination template,\
  **When** I initiate the transfer of the resource,\
  **Then** a transfer form is displayed,\
  **And** the resource sharing method provided by the provider in the resource description is preselected and read-only,\
  **And** the unique resource destination template is preselected,\
  **And** the fields aligned with the template are displayed.
- **AC2 – Multiple Templates Case (Initial Selection):**\
  **Given** I am a consumer with an agreement with a provider to share a resource,\
  **And** the resource sharing method corresponds to **multiple** resource destination templates,\
  **When** I initiate the transfer of the resource,\
  **Then** a transfer form is displayed,\
  **And** the resource sharing method provided by the provider in the resource description is preselected and read-only,\
  **And** the corresponding resource destination templates can be selected (e.g., via dropdown),\
  **And** no other fields are visible in the transfer form until a template is selected.
- **AC3 – Multiple Templates Case (Field Display After Selection):**\
  **Given** I am a consumer with an agreement with a provider to share a resource,\
  **And** the resource sharing method corresponds to multiple resource destination templates,\
  **When** I select one of the resource destination templates,\
  **Then** the fields of that selected template are displayed for input.

**Figma Reference**:

\[https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI?node-id=2-16626&t=SlMqCwPTTKUiDd0A-0\]

\[https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI?node-id=2565-54250&t=bL4oyf3B5mIg54Hp-0\]

**Confluence Page (including conceptual Data Model):**

\[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8341 - A Consumer defines the resource destination address for resource sharing](../README.md) (Epic)

