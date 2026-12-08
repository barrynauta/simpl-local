<!--
key: SIMPL-24060
type: Epic
summary: The Governance Authority evaluates the metadata quality of a Resource description
status: Defined
priority: Low
epic_name: The Governance Authority evaluates the metadata quality of a Resource description
requirement_type: [Functional]
parents: [SIMPL-22687]
children: [SIMPL-27899, SIMPL-27901, SIMPL-27904]
created: 2026-02-16
updated: 2026-12-01
-->

# SIMPL-24060 - The Governance Authority evaluates the metadata quality of a Resource description

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-22687](../README.md) (L2) › SIMPL-24060 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority evaluates the metadata quality of a Resource description**

<!-- field: description -->
## Description

**As** Governance Authority,

**I want** Simpl-Open to automatically evaluate the metadata quality of a submitted resource description or a new version of a resource description by calculating:

- Metadata quality overall score
- Metadata quality dimension score for each defined dimension
- Metadata quality classification for the overall score
- Metadata quality classification for each dimension

**So that** the metadata quality assessment is consistently and objectively determined according to defined evaluation rules.

#### Acceptance Criteria

##### AC1 – Triggering the Evaluation

**Given:** the Governance has received a new resource description or new version of a resource description for publication,

**When** the resource description passes structural and schema validation,

**Then** Simpl-Open automatically executes the metadata quality evaluation process.

##### AC2 – Quality Rule Validation

**Given** a valid resource description

**When** the evaluation process is executed

**Then** all quality rules are validated to be fullfilled or not. A quality rule is counted as 1 if it is validated for a resource description as true or 0 if not.

!\[REDACTED\]

##### AC3 – Dimension Score Calculation

**Given** a valid resource description

**When** the evaluation process is executed

**Then** for each defined quality dimension the dimension quality score is calculated as weighted sum of all quality rules of the respective dimension.

In mathematical terms the score of a dimension **d** for a resource description **rd,** is the sum over all validation of the quality rule **q** for the **rd** times the weight of **q:**

\*!\[REDACTED\]

##### AC4 – Overall Score Calculation

**Given** a valid resource description

**When** the evaluation process is executed

**Then** an metadata quality overall score is calculated as the weighted sum over all dimension quality score.

!\[REDACTED\]|height=79!

##### AC5 – Classification Assignment

**Given** calculated overall and dimension scores

**When** classification rules are applied

**Then** a metadata quality classification is assigned:

- For the overall score
- For each quality dimension

##### AC6 – Output of Evaluation

**Given** the evaluation process is completed

**Then** the evaluation produces structured quality results (scores and classifications)

**And** the results are stored as metadata related to the evaluated resource description.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-22687 - The Governance Authority evaluates the metadata quality of a new resource description or a new version of a resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-27899 - Governance Authority evaluate metadata quality scores for submitted resource description](Story-SIMPL-27899/README.md) (Story)
- 🔗 [SIMPL-27901 - Governance Authority assign metadata quality classifications to evaluation results](Story-SIMPL-27901/README.md) (Story)
- 🔗 [SIMPL-27904 - Governance Authority store metadata quality assessment as related metadata](Story-SIMPL-27904/README.md) (Story)

