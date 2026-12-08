<!--
key: SIMPL-491
type: Story
summary: Semantic Validation of Self-Description
status: DevTeam PBI is ready for Implementation check
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-889]
created: 2024-05-28
updated: 2026-12-01
-->

# SIMPL-491 - Semantic Validation of Self-Description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14687](../../../README.md) (L1) › [SIMPL-14749](../../README.md) (L2) › [SIMPL-889](../README.md) (Epic) › SIMPL-491 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a Governance Authority

I want to validate the semantic of the self-description

So that I can be sure that the SD complies to the specified ontology or schema, which guarantees consistency in the meaning and interpretation of the data.

---

**Technical Details**

All validation requires in general 3 components:

1. The resource to validate
2. The contrainst to validate agains
3. An validation engine

The ressource in this case is the Self-description as a JSON-LD document. The constraints are written in the form of SHACL-Constraints (serialized as turtle file .ttl). The validation engine is described in \[REDACTED\].

The steps of the validation are

1. Read the resource and constraint file
2. -(optional) transform the files, for instance the JSON-LD into an RDF Graph-
3. Call the validation Engine
4. Parse the validation result

**AC:**

- catalogue can read the resource and constraint files
- validation engine performs the comparison
- output is created as correct or failed
- in case of failure a message is delivered to the provider

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-889 - The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description](../README.md) (Epic)

