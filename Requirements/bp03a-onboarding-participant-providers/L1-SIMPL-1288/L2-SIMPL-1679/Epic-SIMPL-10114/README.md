<!--
key: SIMPL-10114
type: Epic
summary: Background service deleting rejected onboarding requests
status: Defined
priority: Low
epic_name: Background service deleting rejected onboarding requests
requirement_type: [Functional]
components: [Onboarding]
parents: [SIMPL-1679]
children: [SIMPL-10115]
created: 2025-01-30
updated: 2026-12-01
-->

# SIMPL-10114 - Background service deleting rejected onboarding requests

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1288](../../README.md) (L1) › [SIMPL-1679](../README.md) (L2) › SIMPL-10114 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Background service deleting rejected onboarding requests**

<!-- field: description -->
## Description

**As a**

Dataspace governance authority

**I want to**

automatically detect rejected onboarding requests with an expired retention timeframe (configurable as a technical parameter) and delete their related data.

**So that**

I can permanently remove organizational data and documents associated with onboarding requests that will not be approved for a dataspace participant.

**Acceptance Criteria**

- **Given that an onboarding request has been rejected, when the request remains rejected for a period exceeding the configured retention timeframe, then the background service automatically deletes the request and all related data**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1679 - Onboarding requests - rejection support](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-10115 - \[API\] Background service deleting rejected onboarding requests](Story-SIMPL-10115/README.md) (Story)

