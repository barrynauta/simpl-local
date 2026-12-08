<!--
key: SIMPL-12637
type: Story
summary: "[API] Resource Destination Address Validation Based on Resource Sharing Method and Consumer Template"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-8341]
created: 2025-04-25
updated: 2026-12-01
-->

# SIMPL-12637 - [API] Resource Destination Address Validation Based on Resource Sharing Method and Consumer Template

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-5395](../../../README.md) (L1) › [SIMPL-5396](../../README.md) (L2) › [SIMPL-8341](../README.md) (Epic) › SIMPL-12637 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** consumer user requesting a resource transfer,

**I want** the resource destination address I provide to be syntactically validated and validated against the resource destination template defined by the selected resource sharing method in the resource description,

**so that** I can ensure the destination address is both syntactically correct and structurally compliant with the expected format.

##### **Acceptance Criteria**

- authorised user
  - valid resource destination address
    - **Given** I am authorised to request a resource transfer,\
      **When** I submit a request including a resource destination address that is syntactically correct and compliant with the resource destination template associated with the selected resource sharing method,\
  **Then** the destination address must pass validation and be accepted.
  - syntactic invalid resource destination address
    - **Given** I am authorised to request a resource transfer,\
      **When** I submit a request with a resource destination address that is syntactically incorrect,\
  **Then** the request must be rejected with a specific error, a descriptive validation message is returned, the process is blocked, and the failure is logged.
  - resource destination address not compliant with the template of the selected resource sharing method
    - **Given** I am authorised to request a resource transfer,\
      **When** I submit a request with a resource destination address that does not conform to the resource destination template associated with the selected resource sharing method,\
      **Then** the request must be rejected with a specific error, a descriptive message is returned, the process is blocked, and the failure is logged.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8341 - A Consumer defines the resource destination address for resource sharing](../README.md) (Epic)

