<!--
key: SIMPL-12291
type: Story
summary: "[API] Resource Source Address Validation Based on Resource Sharing Method and Provider Template"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-8340]
created: 2025-04-14
updated: 2026-12-01
-->

# SIMPL-12291 - [API] Resource Source Address Validation Based on Resource Sharing Method and Provider Template

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14731](../../README.md) (L2) › [SIMPL-8340](../README.md) (Epic) › SIMPL-12291 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** a provider user creating a resource description,

**I want** the resource source that is submitted as part of the resource description to be syntactically validated and validated against the resource source template of the previously selected resource sharing method

**so that** I can ensure that the provided resource source address is syntactically correct and complies with the selected resource sharing method and the associated template.

##### **Acceptance Criteria**

- authorised user
  - valid resource source
    - **Given** I am authorised to manage resource descriptions,\
      **When** I submit a valid resource description including a resource source address, valid for the selected resource sharing method,\
  **Then** I will receive a positive validation message and I am able to publish the resource description to the dataspace catalogue.
  - syntactic invalid resource source
    - **Given** I am authorised to manage resource descriptions,\
      **When** I submit a resource description including a syntactically incorrect resource source address\
  **Then** the resource description must be rejected and I receive an error message.
  - resource source not compliant with the template of the selected resource sharing method
    - **Given** I am authorised to manage resource descriptions,\
      **When** I submit a resource description including a resource source address, not compliant with the resource address template for the resource sharing method selected\
      **Then** the resource description must be rejected and I receive an error message.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8340 - A Provider defines the resource source address for resource sharing](../README.md) (Epic)

