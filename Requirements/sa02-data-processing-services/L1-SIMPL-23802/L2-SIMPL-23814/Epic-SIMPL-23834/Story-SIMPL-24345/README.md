<!--
key: SIMPL-24345
type: Story
summary: Participant applies data normalisation operations to datasets
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-23834]
created: 2026-02-24
updated: 2026-12-01
-->

# SIMPL-24345 - Participant applies data normalisation operations to datasets

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-23802](../../../README.md) (L1) › [SIMPL-23814](../../README.md) (L2) › [SIMPL-23834](../README.md) (Epic) › SIMPL-24345 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant (Data Provider or Data Consumer),

**I want to** apply data normalisation services (`normalize_numeric_min_max`, `normalize_datetime`, `normalize_geographic`) provided by Simpl-Open to my datasets within workflows

**So that** I can improve data quality and prepare datasets for further processing.

**Acceptance criteria:**

**AC1. Normalise numeric values – Min-Max normalisation**

**Given** a dataset containing numerical columns

**And** the configuration specifying which columns must be normalised

**When** the normalise numeric min/max operation is executed

**Then** each configured column is normalized to a \[0,1\] interval using min-max scaling

**And** a new column is created with normalised values

**And** columns with constant values are skipped and logged

**And** the process logs which columns were normalised

**AC2. Normalise datetime values – Standard ISO format**

**Given** a dataset containing datetime columns in heterogeneous formats

**And** the configuration specifying which columns must be normalised

**When** the normalise datetime operation is executed

**Then** values in the configured columns are converted to UTC datetime format

**And** a new column is created in ISO-8601 format (YYYY-MM-DDTHH:MM:SSZ)

**And** rows with unparseable datetime values are removed

**And** missing or invalid columns are skipped with a warning

**And** the process logs which columns were normalised

**AC3. Normalise geographic coordinates – Latitude and longitude**

**Given** a dataset containing latitude and longitude columns

**And** the configuration specifying which columns must be normalised

**When** the normalise geographic operation is executed

**Then** coordinate values in the configured fields are validated and standardised according to defined geographic rules

**And** invalid or inconsistent coordinate values are handled according to the configuration (e.g., corrected, rounded, or removed)

**And** the process logs which fields were normalised and how many values were affected

**4) Technical Info**:

The following libraries will be used to implement the Dagster operations:

- **Pandas** – for data manipulation and normalisation

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23834 - A Participant performs data normalisation](../README.md) (Epic)

