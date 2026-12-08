<!--
key: SIMPL-13919
type: Story
summary: Governance Authority intialization with built-in identity attributes
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-10194]
created: 2025-06-03
updated: 2026-12-01
-->

# SIMPL-13919 - Governance Authority intialization with built-in identity attributes

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10192](../../../README.md) (L1) › [SIMPL-1610](../../README.md) (L2) › [SIMPL-10194](../README.md) (Epic) › SIMPL-13919 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

***Background***

*The Security Attributes Provider is the component responsible for managing the list of identity attributes within a data space. As part of SIMPL-6485, a startup service was implemented to support the initial upload of a default list of identity attributes during component installation. The current implementation also allows this list to be fully customized by technical people during setup.*

*However, this approach lacks support for built-in identity attributes—a predefined set of attributes that must be consistently available across all SIMPL-Open data spaces. To address this:*

1. *The default list will be updated to include the built-in identity attributes as documented here:*\
    *\[REDACTED\]*
2. *The identity attributes contained in the list will be all marked as built in*
3. *Customization of the built-in list during setup will be disabled to preserve consistency. If a Governance Authority needs to introduce additional identity attributes specific to their data space, they can do so manually through the existing UI.*

---

**As a**

Dataspace Governance authority,

**I want**

the Simpl-Open built-in identity attributes to be automatically uploaded in the Security Attributes Provider component when I install my agent,

**So that**

I can ensure a consistent and standardized set of identity attributes is available immediately, reducing manual setup effort and minimizing configuration errors.

**Acceptance Criteria**

1. **GIVEN** I am setting up for the first time the Governance Authority Agent for a data space\
    **WHEN**  I complete all steps of the installation procedure for a Governance Authority agent\
    **THEN** the Simpl-Open built-in identity attributes are automatically stored without manual action
2. **GIVEN** the built-in identity attributes are uploaded\
    **WHEN** I inspect the stored identity attributes\
    **THEN** I can see that the identity attributes are all marked as built-in
3. **GIVEN** I am updating the Governance Authority agent\
    **AND** the previous version of the agent does not have identity attributes flagged as built-in\
    **WHEN** the upload process completes\
    **THEN** the already existing identity attributes whose CODE is equal to a new built-in identity attributes will be updated and marked as built-in

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10194 - Setup default identity attributes in the Governance Authority Agent](../README.md) (Epic)

