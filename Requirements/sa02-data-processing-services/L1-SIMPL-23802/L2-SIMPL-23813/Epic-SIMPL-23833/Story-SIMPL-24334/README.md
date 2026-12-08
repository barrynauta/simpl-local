<!--
key: SIMPL-24334
type: Story
summary: Participant applies data cleaning operations to datasets
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-23833]
created: 2026-02-23
updated: 2026-12-01
-->

# SIMPL-24334 - Participant applies data cleaning operations to datasets

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-23802](../../../README.md) (L1) › [SIMPL-23813](../../README.md) (L2) › [SIMPL-23833](../README.md) (Epic) › SIMPL-24334 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant (Data Provider or Data Consumer),

**I want to** apply data cleaning services (`remove_duplicates`, `fill_missing_values`, `standardise_categorical_values`, `correct_typos`) provided by Simpl-Open to my datasets within workflows

**So that** I can improve data quality and prepare datasets for further processing.

**Acceptance criteria:**

**AC1. Remove duplicates - remove duplicates row**

**Given** a dataset containing duplicate rows

**When** the remove duplicates operation is executed

**Then** duplicate rows are removed

**And** the output dataset has fewer or equal rows than the input

**AC2. Filling missing values - fill missing values with configured rules**

**Given** a dataset containing null values

**And** defined rules for handling missing data

**When** the fill missing values operation is executed

**Then** missing values are replaced according to the defined rules

**And** the resulting dataset contains no missing values in the specified fields

**AC3. Standardise categorical values**

**Given** a dataset containing categorical fields with inconsistent formatting or missing values

**And** the configuration specifying which fields must be standardised

**When** the data standardisation operation is executed

**Then** values in the configured fields are normalised by:

- replacing missing values with an empty string
- converting values to text
- trimming leading and trailing spaces
- converting text to lowercase

**And** the process logs which fields were standardised and how many values were updated

**AC4. Correct typos -  correct typos with missing column**

**Given** a dataset containing textual fields with spelling errors

**And** the configuration specifying which fields must be spell-checked

**When** the correct typos operation is executed

**Then** spelling errors in the configured fields are automatically corrected according to the selected language rules

**And** the process logs which fields were checked and how many values were modified

**4) Technical Info**:

The following libraries will be used to implement the Dagster operations:

- **Pandas** – for data manipulation and cleaning
- **SpellChecker** – for typo detection and correction
  - only languages supported by the library can be used for typo correction.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23833 - A Participant performs data cleaning](../README.md) (Epic)

