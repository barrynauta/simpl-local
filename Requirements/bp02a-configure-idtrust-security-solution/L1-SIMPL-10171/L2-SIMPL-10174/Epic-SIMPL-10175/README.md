<!--
key: SIMPL-10175
type: Epic
summary: Dataspace Governance authority links a subset of identity attributes to an onboarding procedure template
status: Defined
priority: Low
epic_name: Dataspace Governance authority links a subset of identity attributes to an onboarding procedure template
requirement_type: [Functional]
parents: [SIMPL-10174]
children: [SIMPL-7928, SIMPL-8227, SIMPL-18671]
created: 2025-02-03
updated: 2026-12-01
-->

# SIMPL-10175 - Dataspace Governance authority links a subset of identity attributes to an onboarding procedure template

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-10171](../../README.md) (L1) › [SIMPL-10174](../README.md) (L2) › SIMPL-10175 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Dataspace Governance authority links a subset of identity attributes to an onboarding procedure template**

<!-- field: description -->
## Description

*Context: currently the mapping between a participant type and the identity attributes is implemented in the Security Attributes Provider (SAP) component (SIMPL-2611). This mapping is then used in the onboarding to preselect some identity attributes based on applicant participant type. This epic describes that the mapping feature has to be moved into the onboarding component.*

*Motivation:*

1. *User Experience on Identity Attributes Definition*
    1. *The mapping page is separate from the onboarding procedure template definition, leading to a fragmented user experience.*
    2. *Setting up an onboarding procedure requires navigating between two distinct sections of the IAA frontend (onboarding and SAP), making the process less intuitive.*
2. *Domain Model Misalignment*
    1. *The current implementation mixes Onboarding Domain concepts (Onboarding Procedure Templates, Participant Types) with Identity Domain concepts (Identity Attributes, Participant).*
    2. *The participant type is merely a logical grouping of identity attributes for onboarding purposes. Once onboarding is complete, the participant is identified solely by their identity attributes, making the participant type unnecessary in the security model.*

*For more details and modeling information refer to: \[REDACTED\]*

---

**As a**

dataspace governance authority managing the onboarding procedure templates, which are linked to participant types,

**I want**

for each onboarding procedure template, to select identity attributes relevant to the type of participant

**So that**

when a participant applies by selecting a participant type, the corresponding identity attributes are suggested to the onboarding request approvers.

**Acceptance Criteria**

1. **GIVEN** that I am defining an onboarding procedure template for a participant type **WHEN** I open the Identity Attributes section **THEN** I should see the list of all the identity attributes of the data space
2. **GIVEN** that I am defining an onboarding procedure template **WHEN** I open the Identity Attributes section **THEN** I should be able to select one or more identity attributes and mark them as default for all the onboarding requests referencing the template

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10174 - Define identity attributes for an Onboarding Procedure Template](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-7928 - \[API\] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template](Story-SIMPL-7928/README.md) (Story)
- 🔗 [SIMPL-8227 - \[UI\] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Template](Story-SIMPL-8227/README.md) (Story)
- 🔗 [SIMPL-18671 - \[UI\] \[IMPROVEMENT\] Participant detail page - Assign attributes](Story-SIMPL-18671/README.md) (Story)

