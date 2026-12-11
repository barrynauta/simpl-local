<!--
key: SIMPL-10556
type: Story
summary: "[UI] Governance Authority views document validation status for composite rules"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-8529]
created: 2025-02-19
updated: 2026-12-01
-->

# SIMPL-10556 - [UI] Governance Authority views document validation status for composite rules

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-8529](../README.md) (Epic) › SIMPL-10556 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role viewing the information page of a specific onboarding request

**I want**

Via UI, to be able to view the status of the execution of all COMPOSITE rules linked to the documents attached to the onboarding request

**So that**

in every stage of the onboarding request, I can have an overview of the rule execution status for each document and take relevant actions, if necessary.

**Acceptance Criteria**

1. **GIVEN** I am logged in as Tier2 Authorization Operator (NOTARY) **AND** a composite validation rule has been defined on a document **WHEN** I navigate to the details page of an Onboarding Request **THEN** in the document details I should see the rule name, description and its execution status
2. **GIVEN** I am logged in as Tier2 Authorization Operator (NOTARY) **AND** a composite validation rule has been defined on a document **AND** the onboarding request has not been submitted to the governance authority **WHEN** I navigate to the details page of an Onboarding Request **THEN** I should see that the rule is in the NOT EXECUTED status
3. **GIVEN** I am logged in as Tier 2 Authorization Operator (NOTARY) **AND** a composite validation rule has been defined on a document **AND** the onboarding request is IN PROGRESS **WHEN** I submit the Onboarding Request **THEN** I should see that the rule status is RUNNING
4. **GIVEN** I am logged in as Tier2 Authorization Operator (NOTARY) **AND** a composite validation rule has been defined on the documents **AND** a rule execution is in progress **AND** the onboarding request is in the EVALUATING status **WHEN** I navigate to the details page of an Onboarding Request **THEN** I should see a message that invites me to refresh the page to see if the rule execution has finished **AND** no action can be taken on the onboarding request
5. **GIVEN** I am logged in as Tier 2 Authorization Operator (NOTARY) **AND** a composite validation rule has been defined on the document **AND** a rule execution has been completed successfully **WHEN** I navigate to the details page of an Onboarding Request **THEN** I should see that the rule is in the SUCCESS status along with the date of rule execution
6. **GIVEN** I am logged in as Tier 2 Authorization Operator (NOTARY) **AND** a composite validation rule has been defined on the document **AND** the rule execution has been completed with a rejection **WHEN** I navigate to the details page of an Onboarding Request **THEN** I should see that the rule is in the REJECT status along with the date of rule execution **AND** be able to see the list of children rules that have failed and for each failed rule see the REJECT remarks when hovering on the rule status badge
7. **GIVEN** I am logged in as Tier 2 Authorization Operator (NOTARY) **AND** a composite validation rule has been defined on the documents **AND** a rule execution has been completed with an error **WHEN** I navigate to the details page of an Onboarding Request **THEN** I should see that the rule is in the ERROR and see the list of children rules whose outcome is ERROR

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8529 - Governance Authority checks the outcome of rules execution for an onboarding request](../README.md) (Epic)

