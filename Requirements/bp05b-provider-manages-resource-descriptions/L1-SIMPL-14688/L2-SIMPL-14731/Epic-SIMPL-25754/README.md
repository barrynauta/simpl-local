<!--
key: SIMPL-25754
type: Epic
summary: "A Provider defines the resource source address for resource sharing [Improvement]"
status: Defined
priority: Low
epic_name: "A Provider defines the resource source address for resource sharing [Improvement]"
requirement_type: [Functional]
parents: [SIMPL-14731]
created: 2026-04-02
updated: 2026-12-01
-->

# SIMPL-25754 - A Provider defines the resource source address for resource sharing [Improvement]

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14731](../README.md) (L2) › SIMPL-25754 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider defines the resource source address for resource sharing \[Improvement\]**

<!-- field: description -->
## Description

This improvement aims to separate the schema properties from the data address functionality.

The data address property used to be part of the schema before the functionality was developed. Therefore we need to clearly separate the schema from the resource, to avoid coupling.

This is done by:

- Removing the property from the schema and by using dedicated parameters in the data address templates (\[REDACTED\])
- Remove the data handover in the backend (\[REDACTED\])
- Adjusting the UI to use the dedicated parameter instead of a schema property (\[REDACTED\])

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14731 - A Provider adds common metadata to a new Resource description](../README.md) (L2 Requirement)

