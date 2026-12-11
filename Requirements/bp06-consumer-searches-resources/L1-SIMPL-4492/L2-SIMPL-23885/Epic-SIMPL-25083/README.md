<!--
key: SIMPL-25083
type: Epic
summary: A Consumer consults the full contents of a resource description returned by a search request via UI and API
status: In Progress
priority: Low
epic_name: A Consumer consults the full contents of a resource description returned by a search request via UI and API
requirement_type: [Functional]
parents: [SIMPL-23885]
children: [SIMPL-2585, SIMPL-2589, SIMPL-24336, SIMPL-31769]
created: 2026-03-12
updated: 2026-12-03
-->

# SIMPL-25083 - A Consumer consults the full contents of a resource description returned by a search request via UI and API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-4492](../../README.md) (L1) › [SIMPL-23885](../README.md) (L2) › SIMPL-25083 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer consults the full contents of a resource description returned by a search request via UI and API**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Consumer |
| I want | to consult the details of a resource description found by a search from an own catalogue of the data space |
| So that | I can decide on further actions and can start the contract negotiation. |

### Acceptance criteria

| | |
| --- | --- |
| Scenario | Consultation of the details of a resource description found by a search from an own catalogue of the data space |
| Given | I am a Consumer that has requested the details of a resource description from an own catalogue of the data space |
| When | my Governance Authority returns the details of requested resource description |
| Then | all published properties of the resource description are returned via UI and API |
| and | the overall metadata quality score, quality classification is returned |
| and | the metadata quality score and quality classification for each dimension is returned |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23885 - A Consumer consults the details of a resource description returned from an own catalogue by a search request](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-2585 - UI for displaying details in the Quick Search](Story-SIMPL-2585/README.md) (Story)
- 🔗 [SIMPL-2589 - UI for Search "Details" page](Story-SIMPL-2589/README.md) (Story)
- 🔗 [SIMPL-24336 - \[API\] API for retrieving a specific schema version (xfsc-adv-search)](Story-SIMPL-24336/README.md) (Story)
- 🔗 [SIMPL-31769 - \[BE\] A Consumer consults the full contents of a resource description returned by a search request via API](Story-SIMPL-31769/README.md) (Story)

