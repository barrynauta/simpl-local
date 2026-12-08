<!--
key: SIMPL-31860
type: Epic
summary: A Provider performs the decommissioning actions for infrastructure resources that are decommissioned manually
status: In Progress
priority: Low
epic_name: A Provider performs the decommissioning actions for infrastructure resources that are decommissioned manually
requirement_type: [Functional]
parents: [SIMPL-1630]
children: [SIMPL-34627]
created: 2026-08-18
updated: 2026-12-03
-->

# SIMPL-31860 - A Provider performs the decommissioning actions for infrastructure resources that are decommissioned manually

> **Trace:** [BP08 · SIMPL-10771](../../../README.md) (L0) › [SIMPL-1384](../../README.md) (L1) › [SIMPL-1630](../README.md) (L2) › SIMPL-31860 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider performs the decommissioning actions for infrastructure resources that are decommissioned manually**

<!-- field: description -->
## Description

**As** an Infrastructure Provider

**I want** to perform the manual decommissioning actions for infrastructure resources that are decommissioned manually (revoked or terminated usage contracts) when they are no longer needed

**So that** resource utilisation is optimised and costs are reduced

**Acceptance criterion 1 - The infrastructure resource is set to 'Pending decommissioning' when the decommissioning actions need to be performed**

**Given** an infrastructure resource that is no longer needed

**When** the decommissioning of an infrastructure resource is triggered by the Infrastructure Provider

**And** the infrastructure resource is tagged for manual decommissioning in the provisioned infrastructure resources

**Then** the status of the infrastructure resource is set to 'Pending decommissioning' in the provisioned infrastructure resources

**And** the resources pending decommissioning are flagged clearly so that the Provider user is aware about the open actions.

**Acceptance criterion 2 - The Infrastructure Provider sets the status to 'Decommissioned' after performing the decommissioning actions**

**Given** an authenticated Infrastructure Provider user with a role authorising decommissioning related actions

**When** an infrastructure resource has status 'Pending decommissioning'

**Then** the user can set the status of the infrastructure resource to 'Decommissioned'

**Acceptance criterion 3 - The Consumer is notified when the status of the infrastructure resource is set to 'Decommissioned'**

**Given** an authenticated Infrastructure Provider user with a role authorising decommissioning related actions

**And** an infrastructure resource has status 'Pending decommissioning'

**When** the user sets the status of the infrastructure resource to 'Decommissioned'

**Then** the Consumer is notified that the resource was decommissioned

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1630 - Cross-Platform Service Management](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-34627 - \[UI\]\[Integration\]Provider performs Manual Decommissioning for Manually Provisioned Resources](Story-SIMPL-34627/README.md) (Story)

