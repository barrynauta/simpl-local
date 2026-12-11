<!--
key: SIMPL-29436
type: Story
summary: The Governance Authority persists aggregated audit data received from Participant
status: PBI Defined
priority: Low
components: [Observability]
parents: [SIMPL-24858]
created: 2026-06-30
updated: 2026-12-02
-->

# SIMPL-29436 - The Governance Authority persists aggregated audit data received from Participant

> **Trace:** [BP12D · SIMPL-10779](../../../../README.md) (L0) › [SIMPL-24477](../../../README.md) (L1) › [SIMPL-24483](../../README.md) (L2) › [SIMPL-24858](../README.md) (Epic) › SIMPL-29436 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** store validated Participant audit results in the audit repository,

**So that** the data is available for subsequent audit analysis.

##### Acceptance Criteria

##### AC1 - Store and retrieve valid results

**Given** an audit result conforms to the audit-result JSON Schema

**When** the Governance Authority processes it for validation and storage

**Then** the audit result is persisted and retrievable by its result identifier

**And** the stored audit result can be found in Kibana by filtering the audit-results data view on its result identifier.

**And** its metadata, aggregation values, processing status, and evidence are preserved.

##### AC2 - Reject invalid results

**Given** an audit result does not conform to the audit-result JSON Schema

**When** the Governance Authority processes it for validation and storage

**Then** the invalid result is not persisted in the accepted audit-result repository\\

**And** a rejection record is stored containing the validation errors and any available result identifier and Participant identifier.

**And** the rejection record and its validation errors can be found in Kibana by filtering the rejection-records data view on its rejection identifier or any available result identifier.

##### Technical Notes and Dependencies

- Document the accepted-result and rejection-record index names, identifier fields, and example verification queries.
- Where the rejected input contains no identifiers, provide a generated rejection identifier that allows its rejection record to be retrieved.
- Verification requires authorised read access to the relevant Elasticsearch indices.
- Use the GA Elasticsearch audit repository.
- Requires the audit-result contract, JSON Schema, and representative results.
- Participant-to-GA transport is covered separately under SIMPL-24856. This story can be tested with locally supplied results.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24858 - The Governance Authority persists the audit data](../README.md) (Epic)

