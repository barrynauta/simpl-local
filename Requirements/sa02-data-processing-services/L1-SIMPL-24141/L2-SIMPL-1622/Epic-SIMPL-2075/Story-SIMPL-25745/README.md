<!--
key: SIMPL-25745
type: Story
summary: Provider links profiling and lineage report to dataset resource description
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2075]
created: 2026-04-02
updated: 2026-12-01
-->

# SIMPL-25745 - Provider links profiling and lineage report to dataset resource description

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-24141](../../../README.md) (L1) › [SIMPL-1622](../../README.md) (L2) › [SIMPL-2075](../README.md) (Epic) › SIMPL-25745 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Data Provider,

**I want to** embed the minimal profiling and lineage report to the dataset resource description,

**so that** Data Consumers can discover quality information and provenance during search.

##### Technical Details:

- Extent dataset offerings schema with property name profilingReport and lineageReport.
- Property location: dataset offering metadata object.
- Field type: string with JSON format validation.
- Field cardinality: optional single value.
- Schema validation rejects non-string values and invalid JSON format.

#### Acceptance Criteria

##### **AC1**

-**Given** a profiling or lineage report exists for a dataset-

-**When** I publish or update the dataset resource description-

-**Then** the resource description contains a profiling/lineage report property in the dataset offerings schema-

-**And** the property type is string-

**Given** I am a Data Provider with permission to publish a dataset resource description

**And** a profiling report and/or lineage report exists for the dataset

**When** I publish or update the dataset resource description

**Then** I can explicitly provide the profilingReport and/or lineageReport value as part of the publication request

##### **AC2**

-**Given** the submitted json is a syntactically valid json string-

-**When** publication succeeds-

-**Then** the profiling link is discoverable as dataset metadata-

**Given** a submitted dataset resource description contains a profilingReport and/or lineageReport value

**And** the provided value is a syntactically valid JSON string

**When** I submit this resource description for publication

**Then** the profilingReport and/or lineageReport value passes publication validation

**And** the value is stored in the published resource description as dataset metadata

##### **AC3****Given** a resource description that provides a profiling/lineage report property

**And** this report is not a string or not a valid json format

**When** I submit this resource description for publication

**Then** the publication request is rejected with a clear validation error

-**Given** the profiling/lineage property value is not a string or is not a valid json format-

-**When** I submit publication data-

-**Then** schema validation fails-

-**And** the publication request is rejected with a clear validation error-

##### **AC4**

-**Given** the profilingReport or lineageReport property is omitted-

-**When** I submit publication data-

-**Then** publication remains valid for datasets without profiling/lineage output-

**Given** a dataset resource description does not include a profilingReport or lineageReport value

**When** I submit this resource description for publication

**Then** the publication request remains valid without profiling or lineage metadata

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2075 - Participant links data profiling results to resource description](../README.md) (Epic)

