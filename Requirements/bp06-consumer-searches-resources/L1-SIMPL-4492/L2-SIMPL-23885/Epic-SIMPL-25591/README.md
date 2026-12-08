<!--
key: SIMPL-25591
type: Epic
summary: A Consumer consults the policies of a resource description returned by a search request via UI
status: Defined
priority: Low
epic_name: A Consumer consults the policies of a resource description returned by a search request via UI
requirement_type: [Functional]
parents: [SIMPL-23885]
created: 2026-03-31
updated: 2026-12-01
-->

# SIMPL-25591 - A Consumer consults the policies of a resource description returned by a search request via UI

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-4492](../../README.md) (L1) › [SIMPL-23885](../README.md) (L2) › SIMPL-25591 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer consults the policies of a resource description returned by a search request via UI**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Consumer |
| I want | to consult the policies of a resource description found by a search |
| So that | I can decide on further actions and can start the contract negotiation. |

### Acceptance criteria

| | |
| --- | --- |
| Scenario | Consultation of the policies of a resource description found by a search |
| Given | I am authenticated as a Consumer |
| and | I have a role authorising searching |
| When | I consult the details of a resource description returned in a search result via UI |
| Then | the policies are presented in a structured format |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23885 - A Consumer consults the details of a resource description returned from an own catalogue by a search request](../README.md) (L2 Requirement)

