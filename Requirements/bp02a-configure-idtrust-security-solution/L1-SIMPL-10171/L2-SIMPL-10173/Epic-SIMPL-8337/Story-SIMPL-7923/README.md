<!--
key: SIMPL-7923
type: Story
summary: "[UI] Governance Authority manages content check validation rules on onboarding procedure template"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-8337]
created: 2024-11-28
updated: 2026-12-01
-->

# SIMPL-7923 - [UI] Governance Authority manages content check validation rules on onboarding procedure template

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-10173](../../README.md) (L2) › [SIMPL-8337](../README.md) (Epic) › SIMPL-7923 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role, viewing details of an onboarding template for a given participant type.

**I want to**

via UI, manage the list of CONTENT CHECK validation rules for each onboarding procedure template

**So that**

I can define the parameters supporting the automatic validation of the content of a document and support the users with NOTARY role during the approval or rejection process of onboarding requests

**Acceptance Criteria**

1. **GIVEN I am logged in as Tier 2 authorization Manager (*T2IAA_M)* AND I navigate to the read only screen of an onboarding procedure template AND no rules have been created WHEN the Rules tab is opened,  THEN a message is displayed** \*\* **saying that "No rules have been created".** \*\*
2. **GIVEN** I am logged in as Tier 2 authorization Manager (*T2IAA_M)* **AND** I navigate to the read only screen of an onboarding procedure template **AND** rules have been created **WHEN** the Rules tab is opened, **THEN** I should see the list of the already created rules
3. **GIVEN** I am logged in as Tier 2 authorization Manager (*T2IAA_M)* **AND** I navigate to the read only screen of an onboarding procedure template **AND** no document templates have been defined, **WHEN** the Rules tab is opened, **THEN** I should see a message saying that no rules can be created if there are no documents
4. **GIVEN** I am logged in as Tier 2 authorization Manager (*T2IAA_M)* **AND** I navigate to the read only screen of an onboarding procedure template **AND** a document template has been defined, **WHEN** the Rules tab is opened, **THEN** I should see an "Edit Rules" button that allows me to enter the rule editor mode.
5. **GIVEN** I am logged in as Tier 2 authorization Manager (*T2IAA_M)* **AND** I navigate to rule tab of an onboarding procedure template **WHEN** I click the Edit Rules button **THEN** I should see a button that allows me to create a new *Content Check Rule*
6. **GIVEN** I am logged in as Tier 2 authorization Manager (*T2IAA_M),* navigating to the Rules tab in edit mode, **WHEN** I click on the button to create a CONTENT CHECK rule, **THEN** I should see a section that allows me to input the rule name, rule description, document template, enabled flag, required flag, autoapprove flag and the HTTP endpoint of the external validation service
7. **GIVEN** I am logged in as Tier 2 Authorisation Manager (*T2IAA_M)* navigating to the Rules tab of an onboarding procedure template **AND** at least one rule has been defined **WHEN** I click the "Edit Rules" button **THEN** the form to update the rule is shown and I can modify all the fields except from the rule type
8. **GIVEN** I am logged in as Tier 2 Authorisation Manager (*T2IAA_M)* navigating to the Rules tab of an onboarding procedure template **AND** I clicked the Edit rules button **WHEN** I click the "Save Changes" button **THEN** the existing rules are updated and the new ones are created.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8337 - Governance authority creates content check rules for automated document validation](../README.md) (Epic)

