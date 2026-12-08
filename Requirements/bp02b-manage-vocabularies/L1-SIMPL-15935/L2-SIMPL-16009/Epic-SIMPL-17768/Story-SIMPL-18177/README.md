<!--
key: SIMPL-18177
type: Story
summary: Access deprecated vocabulariy versions via API
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-17768]
created: 2025-09-10
updated: 2026-12-07
-->

# SIMPL-18177 - Access deprecated vocabulariy versions via API

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15935](../../../README.md) (L1) › [SIMPL-16009](../../README.md) (L2) › [SIMPL-17768](../README.md) (Epic) › SIMPL-18177 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** user with permissions to manage vocabularies

**I want to** retrieve deprecated vocabulary versions via the API

**so that** I can review or audit historical versions and understand how they affect current resources

**Acceptance Criteria**

**Positive Scenario – Retrieval succeeds**

Given I am an authenticated and authorised user with permissions to manage vocabularies

When I request vocabulary versions including deprecated ones through the API

Then the API returns deprecated vocabulary versions with clear status indicators

And the response includes metadata necessary to maintain reference integrity

**Negative Scenario – Retrieval fails**

Given I am an authenticated and authorised user with permissions to manage vocabularies

When the request to retrieve vocabulary versions fails

Then I am informed that the request could not be completed

And I receive a clear message explaining that the retrieval was unsuccessful

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17768 - The Governance Authority retains deprecated vocabularies for referencing](../README.md) (Epic)

