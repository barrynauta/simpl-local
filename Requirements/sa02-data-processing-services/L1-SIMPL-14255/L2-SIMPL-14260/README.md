<!--
key: SIMPL-14260
type: L2 Requirement
summary: Participant - configures and applies anonymisation techniques to a dataset
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-14255]
children: [SIMPL-14267, SIMPL-14269, SIMPL-14556, SIMPL-14562]
created: 2025-06-16
updated: 2026-12-01
-->

# SIMPL-14260 - Participant - configures and applies anonymisation techniques to a dataset

> **Trace:** [SA02 · SIMPL-16072](../../README.md) (L0) › [SIMPL-14255](../README.md) (L1) › SIMPL-14260 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl shall provide a service that allows a Participant (Data Provider or Data Consumer) to configure and apply anonymisation techniques to datasets, including both techniques applied at the individual field level and techniques applied at the dataset level.

More precisely, Simpl shall support:

- the application of field-level anonymization techniques on structured and un-structured datasets
- the application of data-level anonymization techniques on structured datasets

Simpl may also offer optional capabilities, such as:

- automatic detection of PII (Personally Identifiable Information), where relevant.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14255 - Participant - anonymises a dataset](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-14267 - Participant - configures field-level anonymisation techniques for a dataset](Epic-SIMPL-14267/README.md) (Epic)
- 🔗 [SIMPL-14269 - Participant - configures dataframe-level anonymisation techniques for a dataset](Epic-SIMPL-14269/README.md) (Epic)
- 🔗 [SIMPL-14556 - Participant - applies field-level anonymisation techniques to a dataset](Epic-SIMPL-14556/README.md) (Epic)
- 🔗 [SIMPL-14562 - Participant - applies dataframe-level anonymisation techniques to a dataset](Epic-SIMPL-14562/README.md) (Epic)

