<!--
key: SIMPL-27195
type: L2 Requirement
summary: Data Provider withdraws and reactivates consent assertions
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-26083]
children: [SIMPL-27206, SIMPL-27207]
created: 2026-05-06
updated: 2026-12-01
-->

# SIMPL-27195 - Data Provider withdraws and reactivates consent assertions

> **Trace:** [SA09 · SIMPL-26074](../../README.md) (L0) › [SIMPL-26083](../README.md) (L1) › SIMPL-27195 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl shall enable a Data Provider to withdraw or reactivate a consent assertion, requiring a reason to be provided. Upon each status change, Simpl shall notify all bound Consumers, communicating the reason and informing them that the dataset is no longer accessible for consumption in the case of a withdrawal, or that a new compliant version is available for ingestion in the case of a reactivation.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-26083 - Data Provider manages consent assertion status changes](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-27206 - Data Provider withdraws and reactivates consent assertions](Epic-SIMPL-27206/README.md) (Epic)
- 🔗 [SIMPL-27207 - Data Provider notifies Consumers upon consent assertion status change](Epic-SIMPL-27207/README.md) (Epic)

