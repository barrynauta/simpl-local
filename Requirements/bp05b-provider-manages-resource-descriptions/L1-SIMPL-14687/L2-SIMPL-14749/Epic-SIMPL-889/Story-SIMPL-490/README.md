<!--
key: SIMPL-490
type: Story
summary: Semantic Validation Engine
status: DevTeam PBI is ready for Implementation check
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-889]
created: 2024-05-28
updated: 2026-12-01
-->

# SIMPL-490 - Semantic Validation Engine

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14687](../../../README.md) (L1) › [SIMPL-14749](../../README.md) (L2) › [SIMPL-889](../README.md) (Epic) › SIMPL-490 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a Governance Authority agent

I want integrate a validation engine that is able the validate the semantic of the self-description.

So that I can be sure that the SD complies to the specified ontology or schema, which guarantees consistency in the meaning and interpretation of the data.

---

Technical detail

A potential engine to integrate is \[https://pypi.org/project/pyshacl/\] if we can use python for the validation. For Java \[https://rdf4j.org/\] or Apache Jena provides an validation engine. The Self-Description Tooling already contains an implementation to validate SHACL-Constraints that uses pySHACL \[https://gitlab.eclipse.org/eclipse/xfsc/self-description-tooling/sd-schemas/sd-schemas/-/blob/main/toolchain/check_shacl.py?ref_type=heads\]

Also Gaia-X contains a method for the semantic validation in the repository

\[https://gitlab.eclipse.org/eclipse/xfsc/cat/fc-service\]

\[https://gitlab.eclipse.org/eclipse/xfsc/cat/fc-service/-/blob/main/fc-service-core/src/main/java/eu/xfsc/fc/core/service/verification/VerificationServiceImpl.java?ref_type=heads\]

**Remark**: the method `verifySelfDescription` provides several verification systems. The syntax verification is done in all cases the others can be activated/deactivated by setting the boolean parameters. To check against the vocabulary like DCAT we need to use the `verifySchema` functionality.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-889 - The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description](../README.md) (Epic)

