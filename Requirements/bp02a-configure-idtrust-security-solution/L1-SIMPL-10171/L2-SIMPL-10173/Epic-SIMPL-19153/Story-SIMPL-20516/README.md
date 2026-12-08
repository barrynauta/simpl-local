<!--
key: SIMPL-20516
type: Story
summary: "[UI] Governance Authority Manages eIDAS document on onboarding procedure templates"
status: Ready for DG Acceptance
priority: Medium
impact_on: Business
to_integrate: "Yes"
parents: [SIMPL-19153]
created: 2025-11-10
updated: 2026-12-01
-->

# SIMPL-20516 - [UI] Governance Authority Manages eIDAS document on onboarding procedure templates

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-10173](../../README.md) (L2) › [SIMPL-19153](../README.md) (Epic) › SIMPL-20516 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

Dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role, viewing details of an onboarding procedure template

**I want**

via a UI, to add a document template of type eIDAS to the list of documents of the onboarding template

**So that**

I can enable the submission and evaluation of eIDAS attributes during the onboarding of  a participant

**Acceptance Criteria**

1. **GIVEN** that I am authenticated with the T2IAA_M role\
    **AND** eIDAS login is enabled in the deployment configurations of the onboarding frontend component ^(1)^\
    **WHEN** I click on the "Edit Documents" and then the "Add Documents" button\
    **THEN** I see a dropdown list that contains the item "eIDAS document"
2. **GIVEN** that I am authenticated with the T2IAA_M role\
    **AND** I click on the item to create an "eIDAS Document"\
    **THEN** I see a document template creation form that contains\
    a "Document Name" input text prepopulated with the "eIDAS Document" text\
    a "Document Description" input text prepopulated with the following description "eIDAS Document. Upload your eID identity"\
    a  "Mandatory" toggle default to false\
    a  "Document Type" read-only field with the value of "eIDAS"
3. **GIVEN** that I am authenticated with the T2IAA_M role\
    **AND** the document template of type eIDAS has already been added to the onboarding template via the "Save Changes" button\
    **WHEN** I click on the "Add Documents" button\
    **THEN** I see that the "eIDAS Document" item is disabled\
    **AND** below the "eIDAS Document" label, I see the message "Only one eIDAS document is allowed for each onboarding procedure template"
4. **GIVEN** that eIDAS login is disabled in the deployment configurations of the onboarding frontend component ^(1)^\
    **WHEN** viewing the onboarding procedure template page\
    **THEN** the "eIDAS document" item is not visible in the "Add Documents" dropdown list
5. **GIVEN** that I am an IT system administrator, responsible for installing the onboarding frontend component ^(1)^\
    **WHEN** I read the [deployment documentation](https://code.europa.eu/simpl/simpl-open/development/iaa/fe-onboarding/-/blob/main/documents/deployment-guide/README.md?ref_type=heads) of the component\
    **THEN** I see the property to use to enable or disable the eIDAS login feature\
    **AND** I see that by default the feature is disabled

*(1) By default, this feature is disabled on the component, and should be enabled at deployment time by the IT Administrators installing the component into the agent (see last AC).*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19153 - Governance authority creates eIDAS rules for automated onboarding request validation](../README.md) (Epic)

