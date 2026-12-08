<!--
key: SIMPL-31113
type: Story
summary: A Trusted Governance Authority forwards federated search requests to Trustor Governance Authorities via API
status: PBI INTERNAL QA
priority: Low
components: [Search]
parents: [SIMPL-29156]
created: 2026-08-03
updated: 2026-12-04
-->

# SIMPL-31113 - A Trusted Governance Authority forwards federated search requests to Trustor Governance Authorities via API

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-28853](../../../README.md) (L1) › [SIMPL-27800](../../README.md) (L2) › [SIMPL-29156](../README.md) (Epic) › SIMPL-31113 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Trusted Governance Authority,

**I want to** route search requests to the relevant Trustor Governance Authorities and provide the Consumer's identity attributes via API,

**so that** federated catalogue searches can be executed on behalf of Consumers across dataspaces.

**Acceptance criteria**

**AC 1 positive path:**

**When** I, the Trusted Governance authority receive a valid search request

**And** one or more federated catalogue is selected

**Then** Simpl-Open shall forward the search request to each relevant Trustor Governance Authority via API

**And** include the federated catalogues associated with that Trustor Governance Authority

**And** include the Consumer's public identity attributes

**AC 2 negative path: trustor GA no longer trust trusted governance authority**

**When** I, the Trusted Governance authority receive a valid search request

**And** one or more federated catalogue is selected

**And** there is one federated catalogue selected of a trustor governance authority that no longer consider trusted GA as trusted

**Then** Simpl-Open reject this call to this trustor GA with an error code 502 failed mTLS handshake but continue on the calls to the other selected catalogues.

**AC 3 negative path: catalogue selected which does not belong to a federated GA**

**When** I, the Trusted Governance authority receive a valid search request

**And** one or more federated catalogue is selected

**And** there is one federated catalogue selected which does not belong to a federation

**Then** Simpl-Open reject this call to this trustor GA with an error code 502 failed mTLS handshake but continue on the calls to the other selected catalogues.

### Note

This US is covered with the implementation of

Simpl-34213 for quick search and Simpl-34211 for advanced search and only for linkage to the epic.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29156 - A Trusted Governance Authority forwards federated search requests to Trustor Governance Authorities via API](../README.md) (Epic)

