<!--
key: SIMPL-31516
type: Story
summary: Governance Authority tracks business actions on onboarding data deletions
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31430]
created: 2026-08-12
updated: 2026-12-01
-->

# SIMPL-31516 - Governance Authority tracks business actions on onboarding data deletions

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-31430](../README.md) (Epic) › SIMPL-31516 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Governance Authority

**I want to**

automatically store a business log of all deletion operations performed on onboarding requests and applicant accounts

**so that**

I can ensure accountability and traceability of onboarding data deletion operations.

**Acceptance Criteria**

1. **GIVEN** I am a user with the NOTARY role\
    **WHEN** I delete an onboarding request \
    **THEN** a business log of the deletion is created \
    **AND** the business log contains the identifier of the onboarding request, the organisation name, the participant type, the creation date, and (if the onboarding request is approved) the identifier of the linked participant\
    **AND** the business operation is ONBOARDING_REQUEST_DELETED (1)
2. **GIVEN** I am a user with the APPLICANT role\
    **WHEN** I delete one of my onboarding requests\
    **THEN** a business log of the deletion is created \
    **AND** the business log contains the identifier of the onboarding request, the organisation name, the participant type, the creation date, and (if the onboarding request is approved) the identifier of the linked participant\
    **AND** the business operation is ONBOARDING_REQUEST_DELETED (1)
3. **GIVEN** I am a user with the APPLICANT role\
    **WHEN** I delete my account\
    **AND** the deletion of the account is completed in the background (SIMPL-31693)\
    **THEN** a business log of the deletion is created\
    **AND** the business log contains the ID of the deleted account\
    **AND** the business operation is APPLICANT_ACCOUNT_DELETED (1)
4. **GIVEN** I am a user with the APPLICANT role\
    **WHEN** I delete my account\
    **AND** the deletion of each of my onboarding requests is completed in the background (SIMPL-31693)\
    **THEN** a business log of the deletion is created\
    **AND** the business log contains the identifier of the onboarding request, the organisation name, the participant type and the creation date\
    **AND** the business operation is ONBOARDING_REQUEST_DELETED (1)

(1) Note: after the upgrade of the new logging library in SIMPL-33480, all business operations are in lower case format.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31430 - Governance Authority tracks business actions on onboarding data deletions](../README.md) (Epic)

