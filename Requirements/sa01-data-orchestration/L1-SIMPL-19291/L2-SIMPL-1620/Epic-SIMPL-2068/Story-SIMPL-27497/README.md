<!--
key: SIMPL-27497
type: Story
summary: Provider generates PROV-O lineage report for processed datasets
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2068]
created: 2026-05-12
updated: 2026-12-01
-->

# SIMPL-27497 - Provider generates PROV-O lineage report for processed datasets

> **Trace:** [SA01 · SIMPL-16074](../../../../README.md) (L0) › [SIMPL-19291](../../../README.md) (L1) › [SIMPL-1620](../../README.md) (L2) › [SIMPL-2068](../README.md) (Epic) › SIMPL-27497 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Data Provider,

**I want to** generate machine-readable lineage for each processed dataset,

**so that** provenance can be exchanged and interpreted consistently.

##### Technical Details:

- Output format is JSON-LD aligned to W3C PROV-O context.
- Graph includes at minimum:
- prov:Entity for the transformed dataset
- workflow prov:Activity
- one prov:Activity per extracted service
- prov:Agent from LINEAGE_PARTICIPANT_NAME
- Dataset URI is built from URI_PREFIX + generate_dataset, or URI_PREFIX + run_id fallback.
- Upstream used_input values are represented through prov:used and prov:qualifiedUsage on service activities.
- Entity-level derivation is represented through prov:wasDerivedFrom.
- Entity generation linkage is represented through prov:wasGeneratedBy (and prov:qualifiedGeneration when minimal is false).
- Minimal mode excludes runtime time fields while preserving core graph linkage.
- Persistence is performed through lineage_resource.write_lineage_report, currently implemented for LocalLineageConfig.

#### Acceptance Criteria

##### **AC1****Given** a lineage-enabled successful run with valid prerequisites

**When** lineage output is generated

**Then** a JSON-LD PROV-O report is created

**And** it contains dataset, workflow activity, service activities, and participant agent

##### **AC2****Given** upstream dataset references are available

**When** the report is generated

**Then** upstream links are represented with valid absolute URIs

**And** semantic stitching across runs is supported through those URIs

##### **AC3****Given** service-specific lineage label fields are not provided

**When** the report is generated

**Then** the service op name is used as fallback activity label

**And** report generation remains valid

##### **AC4****Given** required graph inputs cannot be resolved (for example invalid URI or missing required env)

**When** report generation is attempted

**Then** generation is skipped or fails deterministically with stable reason codes

**And** operators receive non-sensitive diagnostic feedback in logs/skip messages

##### **AC5****Given** multiple upstream inputs are defined across service configs

**When** the lineage report is generated

**Then** each upstream input is represented as a separate prov:used entry

-**And** qualified usage nodes are emitted per input in non-minimal mode-

##### **AC6****Given** generate_dataset is not set

**When** the lineage report is generated

**Then** dataset URI is constructed using URI_PREFIX + run_id

**And** the resulting URI is unique per run

##### **AC7****Given** lineage report persistence is executed in current implementation

**When** local lineage config is used

**Then** the report is written to the configured local file_path

**And** S3 persistence remains a follow-up until S3LineageConfig.write_lineage_report is implemented

##### Context:

- Technical Description: \[REDACTED\]
- Relation to SIMPL-25747: business side logic overlapps between those two tickets. The main difference is the technical part\
  -- SIMPL-25747 is about the sensor to catch it\
  -- SIMPL-27497 is about the transformation logic

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2068 - Participant captures dataset lineage for processed datasets](../README.md) (Epic)

