<!--
key: SIMPL-20623
type: Story
summary: "[API] Background service evaluates eIDAS rules"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2199]
created: 2025-11-12
updated: 2026-12-01
-->

# SIMPL-20623 - [API] Background service evaluates eIDAS rules

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-2199](../README.md) (Epic) › SIMPL-20623 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

\_This US describes how the eIDAS rules are evaluated. The outcome of the evaluation can be either SUCCESS or REJECTED according to the  \[REDACTED\] Check SIMPL-20250 for an overview of the creation of eIDAS validation rules.

*High Level Examples:*

1. *eIDAS rule defined to check that the eMailAddress eIDAS identity attribute is present in the uploaded eIDAS document. (eIDASAttribute=emailAddress, condition=IS PRESENT)*
2. *eIDAS rule defined to check the in the eIDAS document the Nationality attribute countryOfResidence contains the "IT" string (eIDASAttribute=Nationality, condition=CONTAINS, conditionValue=IT)*

---

**As a**

Dataspace Governance Authority

**I want to**

evaluate rules of type eIDAS upon applicant submission of the onboarding request

**So that**

Onboarding requests documents of type eIDAS are evaluated according to rules I have predefined, limiting manual interventions

**Acceptance Criteria**

1. **GIVEN** that a rule of type eIDAS has been defined on the eIDAS document template\
    **AND** the *eIDASAttribute* field of the eIDAS rule is set\
    **AND** the *condition* field of the eIDAS rule is valued to "IS PRESENT"\
    **AND** the APPLICANT has uploaded their eIDAS document\
    **AND** the eIDASAttribute is present inside the uploaded eIDAS document\
    **WHEN** the APPLICANT submits the onboarding request\
    **THEN** the rule is evaluated asynchronously\
    **AND** after the evaluation, \*\* the outcome of the rule is SUCCESS
2. **GIVEN** that a rule of type eIDAS has been defined on the eIDAS document template\
    **AND** the *eIDASAttribute* field of the eIDAS rule is set\
    **AND** the *condition* field of the eIDAS rule is valued to "IS PRESENT"\
    **AND** the APPLICANT has uploaded their eIDAS document\
    **AND** the *eIDASAttribute* is not present inside the uploaded eIDAS document\
    **WHEN** the APPLICANT submits the onboarding request\
    **THEN** the rule is evaluated asynchronously\
    **AND** after the evaluation, the outcome of the rule is REJECTED
3. **GIVEN** that a rule of type eIDAS has been defined on the eIDAS document template\
    **AND** the *eIDASAttribute* field of the eIDAS rule is set\
    **AND** the *condition* field of the eIDAS rule is valued to "CONTAINS"\
    **AND** the *conditionValue* of the eIDAS rule is set\
    **AND** the APPLICANT has uploaded their eIDAS document\
    **AND** the *eIDASAttribute* value contains the *conditionValue*\
    **WHEN** the APPLICANT submits the onboarding request\
    **THEN** the rule is evaluated asynchronously\
    **AND** after the evaluation, the outcome of the rule is SUCCESS\*`*`
4. **GIVEN** that a rule of type eIDAS has been defined on the eIDAS document template\
    **AND** the *eIDASAttribute* field of the eIDAS rule is set\
    **AND** the *condition* field of the eIDAS rule is valued to "CONTAINS"\
    **AND** the *conditionValue* of the eIDAS rule is set\
    **AND** the APPLICANT has uploaded their eIDAS document\
    **AND** the *eIDASAttribute* value does not contain the *conditionValue*\
    **WHEN** the APPLICANT submits the onboarding request\
    **THEN** the rule is evaluated asynchronously\
    **AND** after the evaluation, the outcome of the rule is REJECTED
5. **GIVEN** that a rule of type eIDAS has been defined on the eIDAS document template\
    **AND** the APPLICANT has uploaded their eIDAS document\
    **WHEN** the APPLICANT submits the onboarding request\
    **AND** an unexpected error occurs during evaluation\
    **AND** after the evaluation, the outcome of the rule is ERROR

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2199 - Evaluate validation rules upon applicant submission](../README.md) (Epic)

