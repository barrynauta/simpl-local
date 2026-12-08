<!--
key: SIMPL-25079
type: Epic
summary: A Trustor Governance Authority provides resource descriptions matching a forwarded federated search request to a Trusted Governance Authority via API
status: In Progress
priority: Low
epic_name: A Trustor Governance Authority provides resource descriptions matching a forwarded federated search request to a Trusted Governance Authority via API
requirement_type: [Functional]
parents: [SIMPL-25101]
children: [SIMPL-31106]
created: 2026-03-12
updated: 2026-12-03
-->

# SIMPL-25079 - A Trustor Governance Authority provides resource descriptions matching a forwarded federated search request to a Trusted Governance Authority via API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-28855](../../README.md) (L1) › [SIMPL-25101](../README.md) (L2) › SIMPL-25079 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Trustor Governance Authority provides resource descriptions matching a forwarded federated search request to a Trusted Governance Authority via API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** automatically provide resource descriptions returned for a forwarded federated search request to the Trusted Governance Authority via API

**so that** they can be provided to the Consumer.

**Acceptance criteria**

**When** I, the Governance Authority, receive a federated search request from a Trusted Governance Authority

**And** the Consumer is authorised with the identity attributes for searching

**And** the filtered list of resource descriptions is returned

**Then** Simpl-Open automatically forwards them to Trusted Governance Authority requested it via API.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25101 - A Trustor Governance Authority provides resource descriptions matching a forwarded search request to a Trusted Governance Authority](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31106 - A Trustor Governance Authority provides resource descriptions matching a forwarded federated search request to a Trusted Governance Authority via API](Story-SIMPL-31106/README.md) (Story)

