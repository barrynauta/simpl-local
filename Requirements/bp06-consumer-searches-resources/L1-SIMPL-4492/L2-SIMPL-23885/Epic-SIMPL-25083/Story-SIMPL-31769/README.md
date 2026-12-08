<!--
key: SIMPL-31769
type: Story
summary: "[BE] A Consumer consults the full contents of a resource description returned by a search request via API"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Search]
parents: [SIMPL-25083]
created: 2026-08-17
updated: 2026-12-01
-->

# SIMPL-31769 - [BE] A Consumer consults the full contents of a resource description returned by a search request via API

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-4492](../../../README.md) (L1) › [SIMPL-23885](../../README.md) (L2) › [SIMPL-25083](../README.md) (Epic) › SIMPL-31769 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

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
| Then | all published properties of the resource description are returned via API |
| and | the overall metadata quality score, quality classification is returned |
| and | the metadata quality score and quality classification for each dimension is returned |

Note

-This US is covered with the implementation of \[REDACTED\] together with \[REDACTED\] and only for linkage to the epic.-

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25083 - A Consumer consults the full contents of a resource description returned by a search request via UI and API](../README.md) (Epic)

