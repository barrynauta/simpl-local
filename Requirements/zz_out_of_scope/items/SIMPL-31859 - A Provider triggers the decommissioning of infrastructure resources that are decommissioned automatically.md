<!--
key: SIMPL-31859
type: Epic
summary: A Provider triggers the decommissioning of infrastructure resources that are decommissioned automatically
status: Cancelled
priority: Low
epic_name: A Provider triggers the decommissioning of infrastructure resources that are decommissioned automatically
requirement_type: [Functional]
parents: [SIMPL-1630]
created: 2026-08-18
updated: 2026-12-04
-->

# SIMPL-31859 - A Provider triggers the decommissioning of infrastructure resources that are decommissioned automatically

> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider triggers the decommissioning of infrastructure resources that are decommissioned automatically**

<!-- field: description -->
## Description

**As** an Infrastructure Provider

**I want** to trigger the decommissioning of infrastructure resources that are decommissioned automatically (revoked or terminated usage contracts) when they are no longer needed

**So that** resource utilisation is optimised and costs are reduced

**Acceptance criterion 1 - Triggering of decommissioning**

**Given** an infrastructure resource that is no longer needed

**When** the decommissioning of an infrastructure resource is triggered by the Infrastructure Provider

**And** the infrastructure resource is not tagged for manual decommissioning in the provisioned infrastructure resources

**Then** the decommissioning of the infrastructure is triggered automatically

**Acceptance criterion 2 - Successfully triggered decommissioning**

**Given** an infrastructure resource that is no longer needed

**When** the decommissioning of an infrastructure resource is triggered by the Infrastructure Provider

**And** the infrastructure resource is not tagged for manual decommissioning in the provisioned infrastructure resources

**And** the triggered decommissioning was executed successfully

**Then** the status of the infrastructure resource is updated to 'decommissioned'

**And** the Consumer is notified that the resource was decommissioned

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1630 - Cross-Platform Service Management](../../bp08-consume-infrastructure-resource/L1-SIMPL-1384/L2-SIMPL-1630/README.md) (L2 Requirement)

