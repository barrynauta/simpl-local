<!--
key: SIMPL-28410
type: Story
summary: Governance Authority trigger asynchronous recalculation after new profile version activation
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
parents: [SIMPL-24119]
created: 2026-06-02
updated: 2026-12-01
-->

# SIMPL-28410 - Governance Authority trigger asynchronous recalculation after new profile version activation

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24090](../../../README.md) (L1) › [SIMPL-24103](../../README.md) (L2) › [SIMPL-24119](../README.md) (Epic) › SIMPL-28410 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** Simpl-Open to automatically trigger asynchronous recalculation of quality assessments when a new Metadata Quality Profile version becomes active,

**so that** recalculation scales across affected resource descriptions without blocking governance operations.

##### Technical Details:

- Recalculation is triggered when a new Metadata Quality Profile version is published and set as active
- Catalogue detects impacted resource descriptions by schema linkage and publishes asynchronous score-request events to Kafka.
- OpenAPI spec https://code.europa.eu/simpl/simpl-open/integration/resource-discovery/resource-catalogue/federated-catalogue/catalogue-be/-/blob/develop/openapi/tier2-gateway/t2-fc-openapi.yaml?ref_type=heads

##### Sequence Diagram

*\[image: image-2026-06-02-12-01-19-863.png\]*

##### Acceptance Criteria

##### AC1

**When** a new Metadata Quality Profile version is published

**Then** Simpl-Open identifies the resource descriptions linked to a schema affected by the new profile version

**And** Simpl-Open starts an asynchronous recalculation process for each of impacted resource description.

**And** Simpl-Open creates one recalculation work item per impacted resource description

**And** each recalculation work item is traceable to the profile version that triggered recalculation.

##### AC2

**Given** recalculation work is completed for an impacted resource description

**When** the recalculated quality outcome is available

**Then** Simpl-Open persists the recalculated result for that resource description

**And** links the persisted result to the profile version that triggered recalculation.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24119 - The Governance Authority recalculates and stores metadata quality scores and classifications after rule changes](../README.md) (Epic)

