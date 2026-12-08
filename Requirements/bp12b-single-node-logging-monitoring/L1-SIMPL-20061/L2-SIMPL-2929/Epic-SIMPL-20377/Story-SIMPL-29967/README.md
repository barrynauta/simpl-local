<!--
key: SIMPL-29967
type: Story
summary: The predefined recipients of an alert receive a notification
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-20377]
created: 2026-07-08
updated: 2026-12-01
-->

# SIMPL-29967 - The predefined recipients of an alert receive a notification

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-20061](../../../README.md) (L1) › [SIMPL-2929](../../README.md) (L2) › [SIMPL-20377](../README.md) (Epic) › SIMPL-29967 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** a Participant,

**I want** invoke the notification service when an alert is generated

**So that** the recipient(s) predefined in the alert receive a notification

**Acceptance Criteria**

**AC1 – Alert with predefined recipients**

Given an alert with one or more predefined recipients

When the alert is triggered

Then the Notification Service is invoked

And each predefined recipient receives a notification

**AC2 – Alert without predefined recipients**

Given an alert without predefined recipients

When the alert is triggered

Then the Notification Service is not invoked

And no notification is sent

**AC3 – Alert processed multiple times**

Given an alert with predefined recipients

When the same alert is processed multiple times

Then the Notification Service is invoked for each processing occurrence

And the predefined recipients receive a notification for each invocation

**AC4 – Notification Service invocation failure**

Given an alert with predefined recipients

When the alert is triggered

And invocation of the Notification Service fails

Then the failure is logged with sufficient information to identify the alert and the cause

And the alert-processing flow continues without being blocked

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20377 - A Participant generates and sends alerts](../README.md) (Epic)

