<!--
key: SIMPL-18234
type: Story
summary: "[UI] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedure template"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2175]
created: 2025-09-11
updated: 2026-12-01
-->

# SIMPL-18234 - [UI] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedure template

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-3995](../../README.md) (L2) › [SIMPL-2175](../README.md) (Epic) › SIMPL-18234 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*Note for the reviewers: Epic is SIMPL-2175. Not inserted due to lack of Jira permissions.*

*This story is an improvement of \[REDACTED\] and covers a new field "application instructions" to be added to the fields requested upon onboarding procedure template creation and update.*

*Given the new eIDAS rule that is about to be introduced (see \[REDACTED\]) there is the need to help users to understand which documents to upload or which actions to take during their onboarding. This new field, aims to help the GA to outline these instructions and make them visible to the applicants.*

---

**As A**

Dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role, viewing details of an onboarding template

**I want to**

via UI, be able to add a descriptive, human-readable "application instructions"

**So that**

Applicants can read these instructions during the onboarding process and understand which documents to upload and which rules to follow.

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the *Tier 2 authorization manager (T2IAA_M)* role\
    **WHEN** I open the Onboarding Procedure Template creation page\
    **THEN** I want to see a non-mandatory textarea field where I can insert multiline application instructions
2. **GIVEN** I am creating an Onboarding Procedure Template with application instructions\
    **WHEN** I click the button to save changes\
    **THEN** the template is successfully saved with the application instructions included
3. **GIVEN** that I am logged in with the *Tier 2 authorization manager (T2IAA_M)* role\
    **WHEN** I open the Onboarding Procedure Template update page\
    **THEN** I want to see a non-mandatory textarea field where I can update multiline application instructions
4. **GIVEN** I am updating an Onboarding Procedure Template with application instructions\
    **WHEN** I click the button to save changes\
    **THEN** the template is successfully saved with the application instructions included
5. **GIVEN** that I am logged in with the *Tier 2 authorization manager (T2IAA_M)* role\
    **WHEN** I open the Onboarding Procedure Template update page\
    **AND** navigate to the documents or rules tab\
    **THEN** I want to see a warning that suggests "Make sure the application instructions info accurately explains the required documents and rules defined in this section."
6. **GIVEN** that I am logged in with the *Tier 2 authorization manager (T2IAA_M)* role\
    **WHEN** I open the Onboarding Procedure Template detail page\
    **AND** the application instruction field has been filled \
    **THEN** I want to see the application instructions for that onboarding template

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2175 - Onboarding Process Governance Framework - resources/documents](../README.md) (Epic)

