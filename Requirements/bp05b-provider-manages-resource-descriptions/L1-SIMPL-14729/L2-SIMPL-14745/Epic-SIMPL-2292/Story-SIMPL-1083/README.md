<!--
key: SIMPL-1083
type: Story
summary: Simpl Self-Description Frontend
status: Ready for DG Acceptance
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-2292]
created: 2024-06-25
updated: 2026-12-01
-->

# SIMPL-1083 - Simpl Self-Description Frontend

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14729](../../../README.md) (L1) › [SIMPL-14745](../../README.md) (L2) › [SIMPL-2292](../README.md) (Epic) › SIMPL-1083 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a provider user I want to have an interface (using html forms) that I can use to define self-descriptions of various shape constraints defined using the SHACL ontology

- the interface should be dynamic and displayed based on the shape constraints
- we should have no external branding visible on the interface
- the form elements should display possible constraints and validations as data is inputed
- when submitting the form I want a JSON-LD to be created and the shape as defined to be stored on the federated catalogue (with all the prerequisite steps, eg: signing )
- initially the interface (form) should be able to handle shacl vocabulary as presented on SD-Tooling: \[https://gitlab.eclipse.org/eclipse/xfsc/self-description-tooling/sd-creation-wizard-frontend/-/blob/main/documentation/shacl-angular-mapping.md?ref_type=heads\]
- I want the ability to change the shape for which I can define self description

Acceptance Criteria:

- I should be able to select different shapes for which I can create self-descriptions
- inputing incorrect data should provide visual feedback (show errors)
- form should not be able to submit with errors
- when submitting I should be notified of status (success, error)
- I should be able to find the submitted data in the federated catalogue

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2292 - A Provider signs and submits a new Resource description or a new version of a Resource description](../README.md) (Epic)

