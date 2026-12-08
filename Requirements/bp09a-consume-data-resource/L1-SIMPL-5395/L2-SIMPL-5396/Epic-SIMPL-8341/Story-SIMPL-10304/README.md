<!--
key: SIMPL-10304
type: Story
summary: "[API] Extend the Contract Consumption API for Retrieving Available Resource Destination Templates (Consumer)"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-8341]
created: 2025-02-10
updated: 2026-12-01
-->

# SIMPL-10304 - [API] Extend the Contract Consumption API for Retrieving Available Resource Destination Templates (Consumer)

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-5395](../../../README.md) (L1) › [SIMPL-5396](../../README.md) (L2) › [SIMPL-8341](../README.md) (Epic) › SIMPL-10304 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** consumer user requesting the transfer of a resource,

**I want to** retrieve via an API the resource destination templates matching the resource sharing method assigned to the requested resource by the provider,

**so that** I can provide a destination address compliant with the requested sharing method.

**Acceptance Criteria:**

- **Positive case – authorised user**\
  **Given** I am authorised to request resource transfer for a specific resource,\
  **And** the resource has a **resource sharing method** assigned by the provider,\
  **When** I request the **resource destination template(s)** for that resource via the API,\
  **Then** the system retrieves the **resource sharing method** associated with the resource,\
  **And** returns only the template(s) that are valid for that **resource sharing method**, including required metadata.
- **Negative case – unauthorised user**\
  **Given** I am not authorised to request resource transfer for the resource,\
  **When** I attempt to retrieve **resource destination templates** via the API,\
  **Then** I receive an appropriate error response (e.g., **403 Forbidden**).
- **Negative Case – No Matching Template Found**\
  **Given** I am authorised to access the resource,\
  **And** the resource has a **resource sharing method** assigned,\
  **And** no template exists for that sharing method,\
  **When** I request the **destination template** for the resource,\
  **Then** I receive a clear message stating that no template is available for the assigned method.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8341 - A Consumer defines the resource destination address for resource sharing](../README.md) (Epic)

