<!--
key: SIMPL-2949
type: L2 Requirement
summary: A Participant logs business actions when they are performed
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
components: [Observability]
parents: [SIMPL-2953]
children: [SIMPL-531, SIMPL-4113, SIMPL-16063, SIMPL-16064, SIMPL-19558, SIMPL-24991, SIMPL-27208, SIMPL-31430, SIMPL-31431, SIMPL-31432, SIMPL-31451]
created: 2024-07-17
updated: 2026-12-01
-->

# SIMPL-2949 - A Participant logs business actions when they are performed

> **Trace:** [BP12B · SIMPL-10777](../../README.md) (L0) › [SIMPL-2953](../README.md) (L1) › SIMPL-2949 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall support a Participant to automatically log at least following information about logged business actions:

- Timestamp
- Actor performing the business action
- Actor being targeted by the business action (if applicable)
- Action performed
- Extra information: Content will be defined for specific types of business actions, when relevant.

The list of business actions that need to be logged corresponds to the main steps from business processes, and is managed in a configurable reference list.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2953 - A Participant logs business actions](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-531 - \[ENABLER\] Set-up the base standard ELK infrastructure](Epic-SIMPL-531/README.md) (Epic)
- 🔗 [SIMPL-4113 - \[Enabler\] Ingest Business Logs into Monitoring infrastructure](Epic-SIMPL-4113/README.md) (Epic)
- 🔗 [SIMPL-16063 - Governance Authority logs credential actions](Epic-SIMPL-16063/README.md) (Epic)
- 🔗 [SIMPL-16064 - Participant logs credential actions](Epic-SIMPL-16064/README.md) (Epic)
- 🔗 [SIMPL-19558 - A Participant logs business actions when they are performed](Epic-SIMPL-19558/README.md) (Epic)
- 🔗 [SIMPL-24991 - Governance Authority logs federation actions](Epic-SIMPL-24991/README.md) (Epic)
- 🔗 [SIMPL-27208 - Data provider logs business actions performed on consent assertions](Epic-SIMPL-27208/README.md) (Epic)
- 🔗 [SIMPL-31430 - Governance Authority tracks business actions on onboarding data deletions](Epic-SIMPL-31430/README.md) (Epic)
- 🔗 [SIMPL-31431 - Governance Authority tracks participant profile updates](Epic-SIMPL-31431/README.md) (Epic)
- 🔗 [SIMPL-31432 - Participant tracks participant profile updates](Epic-SIMPL-31432/README.md) (Epic)
- 🔗 [SIMPL-31451 - Participant logs security failures during tier 2 communication](Epic-SIMPL-31451/README.md) (Epic)

