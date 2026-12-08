<!--
key: SIMPL-10115
type: Story
summary: "[API] Background service deleting rejected onboarding requests"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-10114]
created: 2025-01-30
updated: 2026-12-01
-->

# SIMPL-10115 - [API] Background service deleting rejected onboarding requests

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1679](../../README.md) (L2) › [SIMPL-10114](../README.md) (Epic) › SIMPL-10115 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*The enhanced business process is described here: \[REDACTED\]*

---

**As a**

Dataspace governance authority

**I want to**

run a background service to identify all the onboarding requests in the state "REJECTED" (see the onboarding request state machine) and for which a retention time (configurable as a technical parameter) is present and exceeded, and delete them along with temporary credentials and uploaded documentation

**So that**

the system does not contain stale and possibly sensitive data for participant whose onboarding requests have been rejected

**Acceptance Criteria**

1. **The background service runs periodically (configurable frequency via cron expression) and detects all the onboarding requests that are in the REJECTED state and where no state changes have been registered for a configurable amount of time.**
2. **Onboarding requests that meet the criteria are automatically deleted along with the related comments, uploaded documents and the user's temporary credentials.**
3. **The system must prevent concurrent executions of the same job in a clustered environment.**
4. **If a batch job fails, the system logs an ERROR-level message containing details about the error.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10114 - Background service deleting rejected onboarding requests](../README.md) (Epic)

