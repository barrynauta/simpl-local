<!--
key: SIMPL-19153
type: Epic
summary: Governance authority creates eIDAS rules for automated onboarding request validation
status: Defined
priority: Low
epic_name: Governance authority creates eIDAS rules for automated onboarding request validation
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
parents: [SIMPL-10173]
children: [SIMPL-20250, SIMPL-20251, SIMPL-20516, SIMPL-20519, SIMPL-20637]
created: 2025-10-06
updated: 2026-12-01
-->

# SIMPL-19153 - Governance authority creates eIDAS rules for automated onboarding request validation

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-10171](../../README.md) (L1) › [SIMPL-10173](../README.md) (L2) › SIMPL-19153 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Governance authority creates eIDAS rules for automated onboarding request validation**

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority,

**I want to**

define an eIDAS rule for an onboarding procedure template by specifying an eIDAS attribute\* and optional expected values for the attribute

**so that**

onboarding requests submitted by users authenticated via eIDAS can be automatically validated

**Acceptance criteria**

1. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type eIDAS **THEN** I want to insert a name, a description, a validity interval for the rule, a flag to state if the rule is enabled or not
2. **GIVEN** that I am defining an onboarding procedure template  **WHEN** I add a rule of type eIDAS **THEN** I want to flag an "auto-approved" field that states that if the rule evaluator evaluates the rule positively **THEN** the onboarding request can be automatically approved
3. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type eIDAS **THEN** I want to flag a "required" field that states that the rule evaluator evaluates the rule negatively, then the onboarding request must be automatically temporarily rejected and resubmitted to the applicant
4. **GIVEN** that I am defining an onboarding procedure template, **WHEN** I add a rule of type eIDAS, **THEN** I want to specify an eIDAS attribute name and either a flag indicating that I only need the attribute to be present or a specific expected value for that attribute.

*\* If multiple eIDAS attributes are requested, multiple eIDAS rules must be created and then combined using COMPOSITE rules (see SIMPL-10508). See [eIDAS attrbute profile](https://ec.europa.eu/digital-building-blocks/sites/display/DIGITAL/eID+Profile?preview=/467109280/817168535/eIDAS%20SAML%20Attribute%20Profile%20v1.4.1_final.pdf) for an overview of the eIDAS attributes. See [eIDAS dashboard](https://eidas.ec.europa.eu/efda/browse/notification/eid-chapter-contacts) for an overview of the attributes supported by member states.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10173 - Configure a ruleset for the automatic validation of onboarding request documents](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-20250 - \[UI\] Governance Authority creates and updates eIDAS rules on onboarding procedure templates](Story-SIMPL-20250/README.md) (Story)
- 🔗 [SIMPL-20251 - \[API\] Governance Authority manages eIDAS rules on onboarding procedure templates](Story-SIMPL-20251/README.md) (Story)
- 🔗 [SIMPL-20516 - \[UI\] Governance Authority Manages eIDAS document on onboarding procedure templates](Story-SIMPL-20516/README.md) (Story)
- 🔗 [SIMPL-20519 - \[API\] Governance Authority Manages eIDAS document on onboarding procedure templates](Story-SIMPL-20519/README.md) (Story)
- 🔗 [SIMPL-20637 - \[API\] Governance Authority retrieves the list of eIDAS attributes](Story-SIMPL-20637/README.md) (Story)

