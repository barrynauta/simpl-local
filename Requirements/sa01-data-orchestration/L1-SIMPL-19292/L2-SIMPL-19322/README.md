<!--
key: SIMPL-19322
type: L2 Requirement
summary: Participant monitors a data orchestration workflow
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-19292]
children: [SIMPL-19338, SIMPL-19339, SIMPL-19340]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19322 - Participant monitors a data orchestration workflow

> **Trace:** [SA01 · SIMPL-16074](../../README.md) (L0) › [SIMPL-19292](../README.md) (L1) › SIMPL-19322 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl shall provide monitoring capabilities that enable the Participant to observe the execution of data orchestration workflows, both during execution and retrospectively, including access to execution logs, data orchestration workflow status indicators, error and exception reporting, and historical run data for audit and troubleshooting purposes. Logs and status information shall be visible as they are produced by the services, and only to Participants who are authorized to view them. Execution logs and historical monitoring data shall remain available for authorized Participants even if the corresponding data orchestration workflow has been deleted, ensuring auditability and traceability.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19292 - Participant monitors and accesses data orchestration workflow execution logs](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-19338 - A Participant views data orchestration workflow logs](Epic-SIMPL-19338/README.md) (Epic)
- 🔗 [SIMPL-19339 - A Participant views the status indicator of a data orchestration workflow](Epic-SIMPL-19339/README.md) (Epic)
- 🔗 [SIMPL-19340 - A Participant views historical data orchestration workflow logs](Epic-SIMPL-19340/README.md) (Epic)

