<!--
key: SIMPL-10979
type: Story
summary: "[UI] Applicant views document content validation status for composite rules"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-8530]
created: 2025-03-07
updated: 2026-12-01
-->

# SIMPL-10979 - [UI] Applicant views document content validation status for composite rules

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-8530](../README.md) (Epic) › SIMPL-10979 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request

**I want**

Via UI, to be able to view the status of the execution of all COMPOSITE rules linked to the documents attached to my onboarding request

**So that**

in every stage of the onboarding request, I can have an overview of the rule execution status for each document, and understand if some documents have to be uploaded again

**Acceptance Criteria**

1. **GIVEN** I am logged in as  Applicant Dataspace Participant (APPLICANT) **AND** a composite validation rule has been defined on a document **WHEN** I navigate to the details page of my Onboarding Request **THEN** in the document details I should see the rule name, description and its execution status
2. **GIVEN** I am logged in as  Applicant Dataspace Participant (APPLICANT) **AND** a composite validation rule has been defined on a document **AND** my onboarding request has not been submitted to the governance authority **WHEN** I navigate to the details page of my Onboarding Request **THEN** I should see that the rule is in the NOT EXECUTED status
3. **GIVEN** I am logged in as  Applicant Dataspace Participant (APPLICANT) **AND** a composite validation rule has been defined on a document **AND** the onboarding request is IN PROGRESS **WHEN** I submit my Onboarding Request **THEN** I should see that the rule status is IN PROGRESS
4. **GIVEN** I am logged in as  Applicant Dataspace Participant (APPLICANT) **AND** a content validation rule has been defined on the documents **AND** a rule execution is in progress **AND** my onboarding request is in the EVALUATING status **WHEN** I navigate to the details page of the Onboarding Request **THEN** I should see a message that invites me to refresh the page to see if the rule execution has finished **AND** no action can be taken on the onboarding request
5. **GIVEN** I am logged in as  Applicant Dataspace Participant (APPLICANT) **AND** a composite validation rule has been defined on the document **AND** a rule execution has been completed successfully **WHEN** I navigate to the details page of my Onboarding Request **THEN** I should see that the rule is in the SUCCESS status along with the date of rule execution
6. **GIVEN** I am logged in as  Applicant Dataspace Participant (APPLICANT) **AND** a composite validation rule has been defined on the document **AND** the rule execution has been completed with a rejection **WHEN** I navigate to the details page of my Onboarding Request **THEN** I should see that the rule is in the REJECT status along with the date of rule execution **AND** a message asking to re-upload the document **AND** be able to see the list of children rules that have failed and for each failed rule see the REJECT remarks when hovering on the rule status badge
7. **GIVEN** I am logged in as Applicant Dataspace Participant (APPLICANT) **AND** a composite validation rule has been defined on the documents **AND** a rule execution has been completed with an error **WHEN** I navigate to the details page of my Onboarding Request **THEN** I should see that the rule is in the ERROR and see the list of children rules whose outcome is ERROR

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8530 - Participant checks the outcome of rules execution for its onboarding requests](../README.md) (Epic)

