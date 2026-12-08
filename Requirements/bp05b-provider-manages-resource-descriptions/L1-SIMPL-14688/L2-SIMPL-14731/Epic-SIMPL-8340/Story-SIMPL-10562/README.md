<!--
key: SIMPL-10562
type: Story
summary: "[API] Extend the SD Tooling API for Retrieving Available Resource Sharing Methods and Templates (Provider)"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-8340]
created: 2025-02-19
updated: 2026-12-01
-->

# SIMPL-10562 - [API] Extend the SD Tooling API for Retrieving Available Resource Sharing Methods and Templates (Provider)

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14731](../../README.md) (L2) › [SIMPL-8340](../README.md) (Epic) › SIMPL-10562 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** a provider user authorised to manage resource descriptions,

**I want to** retrieve via an API a list of available resource sharing methods and their associated templates,

**so that** I can provide a source address compliant with the requested sharing method when completing a resource description.

**Acceptance Criteria:**

- **Positive case**\
  **Given** I am authorised to manage resource descriptions,\
  **When** I request available **resource sharing methods** via the API,\
  **Then** I receive a list of supported **resource sharing methods**, each including its associated template and metadata needed for the resource description.
- **Negative case – unauthorised user**\
  **Given** I am not authorised to manage resource descriptions,\
  **When** I attempt to retrieve available **resource sharing methods** via the API,\
  **Then** I receive an appropriate error response (e.g., **403 Forbidden**).

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8340 - A Provider defines the resource source address for resource sharing](../README.md) (Epic)

