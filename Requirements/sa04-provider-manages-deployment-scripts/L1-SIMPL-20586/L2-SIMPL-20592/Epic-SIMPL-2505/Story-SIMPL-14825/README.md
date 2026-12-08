<!--
key: SIMPL-14825
type: Story
summary: "[DB] Functionality to Add and Manage Infrastructure Provisioning Templates"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2025]
parents: [SIMPL-2505]
created: 2025-06-30
updated: 2026-12-01
-->

# SIMPL-14825 - [DB] Functionality to Add and Manage Infrastructure Provisioning Templates

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20586](../../../README.md) (L1) › [SIMPL-20592](../../README.md) (L2) › [SIMPL-2505](../README.md) (Epic) › SIMPL-14825 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Why:**

To fulfill contractual requirements (INF.005) and aligned with product requirements to have the feature to add and manage VM Provisioning Templates, SIMPL-Open must have a robust database schema to store, retrieve, and manage VM provisioning templates consistently. This ensures Infrastructure Providers can reuse standard configuration templates (CPU, RAM, storage) for provisioning VMs while maintaining consistency.

**What:**

As an Infrastructure Provider,

I want the SIMPL-Open database to store and manage VM provisioning template data reliably,

so that these templates can be used for consistent, automated VM provisioning repeatedly.

**AC:**

**Given** that Infrastructure Providers need to create and manage VM provisioning templates,

**When** the database schema is prepared and migration is applied,

**Then** the system must:

Provide a schema (e.g., `ProvisioningTemplates`) with fields including (for example):

-
  - `ProvisioningTemplateID` (UUID, PK),
-
  - `TemplateName` (string, unique per provider),
-
  - `ProviderID` (FK to Providers table),
-
  - `CPU` (integer),
-
  - `RAM` (integer, in GB),
-
  - `Storage` (integer, in GB),
-
  - `CreatedAt`, `UpdatedAt` timestamps,
-
  - `IsActive` flag for soft deletion,

Enforce **validation constraints** (e.g., positive values for CPU/RAM/Storage),

Enforce **uniqueness constraints** on `TemplateName` within the scope of a provider,

Support efficient indexing for retrieval (e.g., by `ProviderID`, `TemplateName`),

Allow insertion, update, soft deletion, and retrieval of provisioning template records without data inconsistency,

Ensure data integrity in coordination with the API and UI layers during create/update/delete operations

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2505 - A Provider creates a new VM template by providing its building blocks](../README.md) (Epic)

