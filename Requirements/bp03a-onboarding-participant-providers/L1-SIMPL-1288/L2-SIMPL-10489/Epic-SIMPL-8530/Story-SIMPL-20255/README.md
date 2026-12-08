<!--
key: SIMPL-20255
type: Story
summary: "[UI] Applicant views validation status for eIDAS rules"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-8530]
created: 2025-11-03
updated: 2026-12-01
-->

# SIMPL-20255 - [UI] Applicant views validation status for eIDAS rules

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-8530](../README.md) (Epic) › SIMPL-20255 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story describes how the rule executions on eIDAS documents (SIMPL-20516) are shown to End-Users. This user story describes the standard rule execution visualisation that has already been implemented for other rule types. Due to the structure of epics, this behaviour is described again each time a new rule type is introduced.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request

**I want**

Via UI, to be able to view the status of the execution of all eIDAS rules linked to the eIDAS document attached to my onboarding request

**So that**

in every stage of the onboarding request, I can have an overview of the rule execution status for the eIDAS document, and take action if necessary.

**Acceptance Criteria**

1. **GIVEN** I am logged in as Applicant Dataspace Participant (APPLICANT) \
    **AND** an eIDAS validation rule has been defined on the eIDAS document\
    **WHEN** I navigate to the details page of my Onboarding Request\
    **THEN** I see the rule name, description and its execution status in the document details section
2. **GIVEN** I am logged in as Applicant Dataspace Participant (APPLICANT) \
    **AND** an eIDAS validation rule has been defined on the eIDAS document\
    **AND** my onboarding request has not been submitted to the governance authority \
    **WHEN** I navigate to the details page of an Onboarding Request\
    **THEN** I see that the rule is in the NOT EXECUTED status
3. **GIVEN** I am logged in as Applicant Dataspace Participant (APPLICANT) \
    **AND** an eIDAS validation rule has been defined on a document\
    **AND** my onboarding request is IN PROGRESS\
    **WHEN** I submit the Onboarding Request\
    **THEN** I see that the rule status is IN PROGRESS
4. **GIVEN** I am logged in as Applicant Dataspace Participant (APPLICANT) \
    **AND** an eIDAS validation rule has been defined on the documents\
    **AND** a rule execution is in progress\
    **AND** the onboarding request is in the EVALUATING status\
    **WHEN** I navigate to the details page of an Onboarding Request\
    **THEN** I  see a message that invites me to refresh the page to see if the rule execution has finished\
    **AND** no action can be taken on the onboarding request
5. **GIVEN** I am logged in as Applicant Dataspace Participant (APPLICANT) \
    **AND** an eIDAS validation rule has been defined on the document\
    **AND** a rule execution has been completed successfully\
    **WHEN** I navigate to the details page of my Onboarding Request\
    **THEN** I see that the rule is in the SUCCESS status, along with the date of rule execution
6. **GIVEN** I am logged in as Applicant Dataspace Participant (APPLICANT) \
    **AND** an eIDAS validation rule has been defined on the document\
    **AND** the rule execution has been completed with a rejection\
    **WHEN** I navigate to the details page of my Onboarding Request\
    **THEN** I see that the rule is in the REJECT status. along with the date of rule execution \
    **AND** I see the REJECT remark when hovering on the rule status badge, saying that the uploaded document is invalid

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8530 - Participant checks the outcome of rules execution for its onboarding requests](../README.md) (Epic)

