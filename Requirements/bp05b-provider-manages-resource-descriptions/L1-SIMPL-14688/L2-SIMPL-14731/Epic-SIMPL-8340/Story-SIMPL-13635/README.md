<!--
key: SIMPL-13635
type: Story
summary: "[API] Resource Source Address Validation Upon Provider Resource Submission"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-8340]
created: 2025-05-27
updated: 2026-12-01
-->

# SIMPL-13635 - [API] Resource Source Address Validation Upon Provider Resource Submission

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14731](../../README.md) (L2) › [SIMPL-8340](../README.md) (Epic) › SIMPL-13635 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** provider,

**I want to** validate a resource source address submitted as part of the resource description,

**so that** I can ensure the resource source address is valid before completing the submission process.

**Acceptance Criteria:**

- **AC1 – Successful Validation**\
  **Given** I am a provider filling in a resource source address based on a resource source template\
  **And** all fields are valid with respect to the template (correct types, formats, and values),\
  **When**   I submit the resource source address \
  **Then** the submitted resource source address is successfully validated against resource source template,\
  **And** a success message is shown, and the resource source address is stored.
- **AC2 – Failed Validation**\
  **Given** I am a provider filling in a resource source address based on a resource source template\
  **And** some provided input is not valid for the selected template\
  **When**  I submit the resource source address\
  **Then** validation against the selected template fails\
  **And** the validation errors are displayed\
  **And** the submission is blocked until all validation issues are resolved.

**Link to Figma mockup:**

[https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI?node-id=2369-12311&t=LT29Q6aB2kEPn6ew-0](https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI?node-id=2565-53401&t=Tg2TKqZO3dR3zidj-4)

**Confluence Page (including conceptual Data Model):**

\[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8340 - A Provider defines the resource source address for resource sharing](../README.md) (Epic)

