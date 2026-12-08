<!--
key: SIMPL-13565
type: Story
summary: "[UI] Selecting, Filling, and Submitting the Resource Source Template (Provider)"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-8340]
created: 2025-05-23
updated: 2026-12-01
-->

# SIMPL-13565 - [UI] Selecting, Filling, and Submitting the Resource Source Template (Provider)

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14731](../../README.md) (L2) › [SIMPL-8340](../README.md) (Epic) › SIMPL-13565 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** provider,

**I want to** select a resource source template associated with a sharing method, fill in the required details, and submit it as part of the resource description,

**so that** I can configure and provide the necessary source address and metadata for resource sharing.

**Acceptance Criteria:**

- **AC1 – Template Selection**\
  **Given** I have selected a resource sharing method,\
  **When** I view the associated resource source templates,\
  **Then** I should be able to select one template from the list.
- **AC2 – Display of Template Fields**\
  **Given** a resource source template is selected,\
  **When** the UI loads,\
  **Then** I should see all fields defined by the selected template, including required and optional fields.
- **AC3 – Submission Action**\
  **Given** the template fields are displayed,\
  **When** I fill in the form\
  **And** I click the "Submit" button,\
  **Then** the data should be submitted for validation.

**Link to Figma mockup:**

\[https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI?node-id=2369-12311&t=LT29Q6aB2kEPn6ew-0\]

https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI?node-id=2565-53401&t=Tg2TKqZO3dR3zidj-4

**Confluence Page (including conceptual Data Model):**

\[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8340 - A Provider defines the resource source address for resource sharing](../README.md) (Epic)

