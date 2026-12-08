<!--
key: SIMPL-25071
type: Epic
summary: A Consumer selects federated catalogues for quick search via UI and API
status: In Progress
priority: Low
epic_name: A Consumer selects federated catalogues for quick search via UI and API
requirement_type: [Functional]
parents: [SIMPL-25100]
children: [SIMPL-31102, SIMPL-33462, SIMPL-33471, SIMPL-33996, SIMPL-34213]
created: 2026-03-12
updated: 2026-12-03
-->

# SIMPL-25071 - A Consumer selects federated catalogues for quick search via UI and API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-1329](../../README.md) (L1) › [SIMPL-25100](../README.md) (L2) › SIMPL-25071 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer selects federated catalogues for quick search via UI and API**

<!-- field: description -->
## Description

**As a** Consumer

**I want** to be able to select one or more catalogues from one or more federated data spaces in which the quick search is performed

**so that** I can find resource descriptions of the selected resource types.

**Acceptance criteria**

**Given** I am authenticated as a Consumer

**And** I have a role authorising searching

**When** I start quick search

**Then** Simpl-Open allows me to select one or more federated catalogues via UI and API

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25100 - A Consumer searches in the catalogues of a federated data space](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31102 - \[UI\] A Consumer selects federated catalogues for quick search via UI](Story-SIMPL-31102/README.md) (Story)
- 🔗 [SIMPL-33462 - \[API Implementation\] extend API to request quick search from query-mapper of GA (xfsc-adv-search)](Story-SIMPL-33462/README.md) (Story)
- 🔗 [SIMPL-33471 - \[API Implementation\] Federated Catalogues Retrieve API (xfsc-adv-search)](Story-SIMPL-33471/README.md) (Story)
- 🔗 [SIMPL-33996 - \[API Implementation\] Federated Catalogues Retrieve API (query-mapper)](Story-SIMPL-33996/README.md) (Story)
- 🔗 [SIMPL-34213 - \[API Implementation\] - extend API to request quick search from query-mapper of trusted GA (query mapper adapter)](Story-SIMPL-34213/README.md) (Story)

