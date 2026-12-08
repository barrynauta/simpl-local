<!--
key: SIMPL-10305
type: Story
summary: "[UI] Viewing the Resource Destination Templates (Consumer)"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-8341]
created: 2025-02-10
updated: 2026-12-01
-->

# SIMPL-10305 - [UI] Viewing the Resource Destination Templates (Consumer)

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-5395](../../../README.md) (L1) › [SIMPL-5396](../../README.md) (L2) › [SIMPL-8341](../README.md) (Epic) › SIMPL-10305 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** a consumer,

**I want** to view the resource sharing method assigned to the resource by the provider and see the associated resource destination template(s),

**so that** I can understand how I am expected to provide destination details.

##### **Acceptance Criteria**

###### **Viewing Sharing Method and Destination Templates**

- **Given** I am logged in as a consumer
- **When** I navigate to the **"Transfer details"** section
- **Then** I should see:
-
  - The **resource sharing method** assigned to the resource by the provider, displayed as **non-editable**
-
  - The **resource destination template(s)** associated with the selected sharing method

##### **Offer Type Behavior Examples**

The UI adapts based on the type of resource and the associated sharing method:

###### **Data Offering**

- One or more destination templates may be associated with the resource sharing method.
- The UI displays all required fields from the applicable template(s) for the consumer to complete the destination address.

###### **Infrastructure Offering**

-\
  For the **Infrastructure** consumption mode, a dedicated destination template is available.
-\
  The template requires the consumer to provide an **email address**.
-\
  The access credentials will be delivered to the email address specified in the template.

**Figma Reference (Template selection)**:

\[https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI?node-id=2-16626&t=MHa3IugPr8IrF0C1-0\]

**Figma Reference (Data offering)**:

\[https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI?node-id=2565-54252&t=7DKk6YfLbt2KY7mw-4\]

**Figma Reference (Infrastructure offering)**:

\[https://www.figma.com/design/YZZ6QWqLcVHlNhjnI81Wzm/Catalogue--negotiation-and-transfer-UX-UI?node-id=2068-7833&t=gZNjuGRLLd6SBte5-0\]

**Confluence Page (including conceptual Data Model):**

\[REDACTED\]

*\[image: image-2025-05-28-15-54-41-995.png\]*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8341 - A Consumer defines the resource destination address for resource sharing](../README.md) (Epic)

