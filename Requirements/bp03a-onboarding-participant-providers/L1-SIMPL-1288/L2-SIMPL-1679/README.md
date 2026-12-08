<!--
key: SIMPL-1679
type: L2 Requirement
summary: Onboarding requests - rejection support
status: Defined
priority: Low
impact_on: Requirements
published: "Yes"
requirement_type: [Functional]
requirement_priority: Must
components: [Onboarding, IAA]
parents: [SIMPL-1288]
children: [SIMPL-2217, SIMPL-2223, SIMPL-2227, SIMPL-10114]
created: 2024-07-03
updated: 2026-12-01
-->

# SIMPL-1679 - Onboarding requests - rejection support

> **Trace:** [BP03A · SIMPL-10765](../../README.md) (L0) › [SIMPL-1288](../README.md) (L1) › SIMPL-1679 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Requirement priority: **Must** · Impact on: **Requirements**

<!-- field: description -->
## Description

Simpl shall provide a UI and an API where:

- the data space governance authority can reject the onboarding procedure request.
- the data space governance authority produces a report on the rejection causes, requests missing documentation or additional arbitrary documentation to re-evaluate the onboarding request.
- the data space governance authority can permanently close the onboarding request or establish a time frame (expiration) in which the request will be automatically deleted by the system if no action has been taken.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1288 - Onboarding of a new data space participant - review of the onboarding request](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-2217 - Rejecting onboarding request](Epic-SIMPL-2217/README.md) (Epic)
- 🔗 [SIMPL-2223 - Background service rejecting onboarding requests after expiration timeframe](Epic-SIMPL-2223/README.md) (Epic)
- 🔗 [SIMPL-2227 - Rejecting onboarding request – setting an expiration timeframe](Epic-SIMPL-2227/README.md) (Epic)
- 🔗 [SIMPL-10114 - Background service deleting rejected onboarding requests](Epic-SIMPL-10114/README.md) (Epic)

