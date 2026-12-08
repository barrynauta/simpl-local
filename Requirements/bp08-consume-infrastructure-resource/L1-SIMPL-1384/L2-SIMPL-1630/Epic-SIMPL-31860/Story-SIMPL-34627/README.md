<!--
key: SIMPL-34627
type: Story
summary: "[UI][Integration]Provider performs Manual Decommissioning for Manually Provisioned Resources"
status: PBI INTERNAL QA
priority: High
components: [Infrastructure Management]
release: [Major Release Q4-2026]
parents: [SIMPL-31860]
created: 2026-10-09
updated: 2026-12-03
-->

# SIMPL-34627 - [UI][Integration]Provider performs Manual Decommissioning for Manually Provisioned Resources

> **Trace:** [BP08 · SIMPL-10771](../../../../README.md) (L0) › [SIMPL-1384](../../../README.md) (L1) › [SIMPL-1630](../../README.md) (L2) › [SIMPL-31860](../README.md) (Epic) › SIMPL-34627 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want** to handle the manual decommissioning for resources that were manually provisioned,

**so that** when a decommission request is triggered, the system updates the resource status to reflect pending manual decommission outside SIMPL-Open, and allows me to confirm the operation by updating the status and dispatching an email notification to the Consumer.

###### Acceptance Criteria – Positive Scenarios

AC1 – Decommission Trigger Updates Status to "AWAITING MANUAL DECOMMISSION"

- Given an active provisioned resource that was marked with a MANUAL provisioning mechanism
- When a decommission event is triggered for that resource
- Then Infrastructure deployment script manager suppresses automated decommission process
- And updates the resource entry status on the Provisioned Resources dashboard to "AWAITING MANUAL DECOMMISSION".

AC2 – Manual Action in Provisioned Resources Dashboard

- Given a resource is in the "AWAITING MANUAL DECOMMISSION" status on the Provisioned Resources dashboard
- When I open the row-level Action menu for that resource entry
- Then the menu exposes an explicit action option: "Send Email"

AC3 – Decommission Confirmation, Status Update & Email Dispatch

- Given I have completed the physical infrastructure teardown and resource cleanup outside SIMPL-Open
- When I click the "Send Email" action for the target resource
- Then the platform updates the resource status to "DECOMMISSIONED"
- And automatically dispatches a decommissioning confirmation email to the Consumer's registered email address

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31860 - A Provider performs the decommissioning actions for infrastructure resources that are decommissioned manually](../README.md) (Epic)

