<!--
key: SIMPL-31106
type: Story
summary: A Trustor Governance Authority provides resource descriptions matching a forwarded federated search request to a Trusted Governance Authority via API
status: PBI INTERNAL QA
priority: Low
components: [Search]
parents: [SIMPL-25079]
created: 2026-08-03
updated: 2026-12-04
-->

# SIMPL-31106 - A Trustor Governance Authority provides resource descriptions matching a forwarded federated search request to a Trusted Governance Authority via API

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-28855](../../../README.md) (L1) › [SIMPL-25101](../../README.md) (L2) › [SIMPL-25079](../README.md) (Epic) › SIMPL-31106 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** automatically provide resource descriptions returned for a forwarded federated search request to the Trusted Governance Authority via API

**so that** they can be provided to the Consumer.

**Acceptance criteria**

**When** I, the Governance Authority, receive a federated search request from a Trusted Governance Authority

**And** the Consumer is authorised with the identity attributes for searching

**Then** Simpl-Open replies to trusted governance authority with the resource descriptions matching the search criteria.

**Note:**

This US is covered with the implementation of \[REDACTED\] for quick search results and \[REDACTED\] for advanced search results and only for linkage to the epic.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25079 - A Trustor Governance Authority provides resource descriptions matching a forwarded federated search request to a Trusted Governance Authority via API](../README.md) (Epic)

