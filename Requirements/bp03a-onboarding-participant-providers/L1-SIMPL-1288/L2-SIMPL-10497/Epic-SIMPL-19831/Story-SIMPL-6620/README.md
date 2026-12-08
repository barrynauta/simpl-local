<!--
key: SIMPL-6620
type: Story
summary: "[API] Event Log for status changes"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19831]
created: 2024-10-25
updated: 2026-12-01
-->

# SIMPL-6620 - [API] Event Log for status changes

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10497](../../README.md) (L2) › [SIMPL-19831](../README.md) (Epic) › SIMPL-6620 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

Dataspace Governance authority

**I want to**

be sure that the onboarding app keeps track of all the status changes of an onboarding request (see \[REDACTED\]

**So that**

I am able to better reconstruct the workflow of the onboarding request and lays the groundwork for a notification/warning system that helps the parties involved in the onboarding request (e.g. notify the NOTARY when the request transitions to IN REVIEW or notify the APPLICANT when the request transitions to IN PROGRESS, REJECTED or APPROVED).

**Acceptance Criteria**

1. **When the state of the onboarding request changes due to an action of the involved parties, an event of type STATUS CHANGED must be inserted in the event log table described here** \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19831 - Monitoring and warning of onboarding request status change](../README.md) (Epic)

