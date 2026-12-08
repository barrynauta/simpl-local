<!--
key: SIMPL-224
type: Story
summary: Integrate the Schema Creation with the Frontend
status: Ready for DG Acceptance
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-12883]
created: 2024-04-25
updated: 2026-12-01
-->

# SIMPL-224 - Integrate the Schema Creation with the Frontend

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11264](../../../README.md) (L1) › [SIMPL-11316](../../README.md) (L2) › [SIMPL-12883](../README.md) (Epic) › SIMPL-224 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

'+**As a**+ governance authority **I want** define mandatory and optional attributes for self descriptions of service offerings for Apps, Data and Infra to define **so that** a quality of self descriptions can be assured.

**Linked Sovereign X US ID:** TAE_US_027, TAE_US_028, TAE_US_029

**Technical specification:**

The GAIA-X Trustframework defines a vocabulary used for Self Descriptions ( \[https://gaia-x.gitlab.io/policy-rules-committee/trust-framework/\]). XFSC provides an SD Tooling (\[https://gitlab.eclipse.org/eclipse/xfsc/self-description-tooling)\] to create self descriptions based on a vocabulary (\[https://gitlab.eclipse.org/eclipse/xfsc/self-description-tooling/sd-schemas/sd-schemas\]). Currently it supports two different context areas: GAX-Core (GAIA-X) and Trusted Cloud (\[https://gitlab.eclipse.org/eclipse/xfsc/self-description-tooling/sd-schemas/sd-schemas/-/tree/main/single-point-of-truth/yaml?ref_type=heads).\]

The task is to create a context "SIMPL" defining the vocabulary based on GAIA-X vocabulary to extend the vocabulary by SIMPL based entities like APP, Data and Infra similar as it is down for Trusted Cloud (\[https://gitlab.eclipse.org/eclipse/xfsc/self-description-tooling/sd-schemas/sd-schemas/-/tree/main/single-point-of-truth/yaml/trusted-cloud).\]

Documentation about the SD Tooling and the SD Schema Creator.

**In-scope:**

- Run the pipeline
- result SHACL Shapes and Ontology
- Integrate the generated SHACL Constraints and Ontology with the Frontend
- Test the complete System that the properties are correctly shown and a SD can be created

+**Acceptance Criteria:**+

**1. The vocabulary is integrated in SD Wizard Frontend (can be selected in the drop down box of the front-end as "SIMPL")**

**2. The SD Wizard creates the SD based on this vocabulary**

**3. The SD Wizard validates the entries correctly**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12883 - Governance Authority – providing details of a new resource description schema via UI and API](../README.md) (Epic)

