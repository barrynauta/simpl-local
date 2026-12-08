<!--
key: SIMPL-1612
type: L2 Requirement
summary: Tier 2 identity attributes configuration
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
components: [IAA]
release: [Minor Release Q3-2024]
parents: [SIMPL-10192]
children: [SIMPL-24949, SIMPL-24950]
created: 2024-07-03
updated: 2026-12-01
-->

# SIMPL-1612 - Tier 2 identity attributes configuration

> **Trace:** [BP02A · SIMPL-18783](../../README.md) (L0) › [SIMPL-10192](../README.md) (L1) › SIMPL-1612 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

SIMPL shall provide a UI and API where:

- a data space authority end user, with appropriate roles, can view the list of available identity attributes
- a data space authority end user, with appropriate roles, can create a new identity attribute
- a data space authority end user, with appropriate roles, can modify an existing identity attribute
- a data space authority end user, with appropriate roles, can enable/disable an existing identity attribute
- a data space authority end user, with appropriate roles, can remove an existing unused identity attribute
- a data space authority end user, with appropriate roles, can enable an existing identity attribute to be assignable to Tier 1 roles. Assigned identity attributes will be included in the Tier 1 user credential that belongs to that role
- a data space authority end user, with appropriate roles, can mark identity attributes as public and federable

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10192 - Configure Dataspace Identity Attributes](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-24949 - Governance Authority marks identity attributes as public](Epic-SIMPL-24949/README.md) (Epic)
- 🔗 [SIMPL-24950 - Governance Authority marks identity attributes as federable](Epic-SIMPL-24950/README.md) (Epic)

