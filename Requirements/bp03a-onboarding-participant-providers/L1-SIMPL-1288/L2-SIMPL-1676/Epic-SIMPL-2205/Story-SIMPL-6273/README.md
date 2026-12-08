<!--
key: SIMPL-6273
type: Story
summary: "[API] Manage the Onboarding Request states as a state machine"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2205]
created: 2024-10-16
updated: 2026-12-01
-->

# SIMPL-6273 - [API] Manage the Onboarding Request states as a state machine

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2205](../README.md) (Epic) › SIMPL-6273 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority

**I want to**

manage state changes using the state machine described here \[REDACTED\]

**so that**

the transition between states is enforced by considering the current state and the role of the user (APPLICANT or NOTARY)

**Acceptance Criteria**

1. **the system logic related to approval (SIMPL-5504), rejection (SIMPL-5505), submission (SIMPL-6284), request for revision (SIMPL-6270) of an onboarding request uses the state machine to validate state changes**
2. **the system keeps track of the timestamp of the latest state change**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests](../README.md) (Epic)

