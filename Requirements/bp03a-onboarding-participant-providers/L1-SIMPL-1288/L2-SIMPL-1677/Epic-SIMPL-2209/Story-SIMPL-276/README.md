<!--
key: SIMPL-276
type: Story
summary: "[UI] Onboarding administration dashboard for NOTARY role – requests filtering"
status: Ready for DG Acceptance
priority: High
release: [Minor Release Q3-2024]
parents: [SIMPL-2209]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-276 - [UI] Onboarding administration dashboard for NOTARY role – requests filtering

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1677](../../README.md) (L2) › [SIMPL-2209](../README.md) (Epic) › SIMPL-276 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the NOTARY role, in the onboarding administration dashboard, viewing the onboarding requests table list

**I want to**

have a filter section where I can specify either which status or requester email I'm looking for

**So that**

I view only the onboarding requests I'm looking for

**Linked Sovereign X US ID:** ARU_US_031

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user with the NOTARY role, when I access the onboarding administration dashboard and view the onboarding requests table list, there should be a filter section available.**
2. **Given the filter section, when I specify a particular status (e.g., "in progress", "accepted", "rejected") and apply the filter, the onboarding requests table list should display only the requests that match the specified status.**
3. **Given the filter section, when I specify a particular requester email and apply the filter, the onboarding requests table list should display only the requests submitted by the specified requester email.**
4. **Given the filter section, when I apply multiple filters simultaneously (e.g., status and requester email), the onboarding requests table list should display only the requests that satisfy all specified filter criteria, allowing for more refined search results.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2209 - Approving onboarding request procedure - UI](../README.md) (Epic)

