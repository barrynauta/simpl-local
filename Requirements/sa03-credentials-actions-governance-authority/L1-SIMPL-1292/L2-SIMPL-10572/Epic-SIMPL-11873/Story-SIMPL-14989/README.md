<!--
key: SIMPL-14989
type: Story
summary: "[UI] Dataspace Governance Authority manages participant active credential from participant details page"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-07-04
updated: 2026-12-01
-->

# SIMPL-14989 - [UI] Dataspace Governance Authority manages participant active credential from participant details page

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14989 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, viewing the Participant Detail Page in the Dataspace Governance Authority agent

**I want to**

have contextual actions available on the participant details page

**So that**

I can manage the lifecycle of the credential

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I access a participant's detail page\
    **AND** the participant has an active credential\
    **THEN** I see the buttons "Suspend Credential" and "Revoke Credential"\
    **AND** the buttons are clickable
2. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I access a participant's detail page\
    **AND** the participant does not have an active credential\
    **THEN** I see the buttons "Suspend Credential" and "Revoke Credential"\
    **AND** the buttons are disabled
3. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the participant has an active credential\
    **AND** I click on the button to revoke a credential\
    **THEN** the system first displays a warning alert stating:\
    "You are about to revoke an active credential from an organisation. This will prevent the organisation from operating again inside the dataspace using these credentials. Do you wish to proceed?"\
    **AND** I must explicitly acknowledge this warning before the action proceeds\
    **AND** after acknowledging the credential is revoked, Suspend and Revoke buttons are disabled
4. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the participant has an active credential\
    **AND** I click on the button to suspend a credential\
    **THEN** the system first displays a warning alert stating:\
    "You are about to suspend an active credential from an organisation. This will temporarily prevent the organisation from operating again inside the dataspace using these credentials until they are reactivated. Do you wish to proceed?"\
    **AND** I must explicitly acknowledge this warning before the action proceeds\
    **AND** after acknowledging the credential is suspended, the "Suspend credential" button is replaced by a "Re-activate Credential" button
5. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the participant has a suspended credential\
    **AND** I click on the button to re-activate the respective credential\
    **THEN** the system first displays a warning alert stating:\
    "You are about to reactivate a credential from an organisation. This will allow the organisation to continue operating inside the dataspace. Do you wish to proceed?"\
    **AND** I must explicitly acknowledge this warning before the action proceeds\
    **AND** the "Re-activate Credential" button is replaced by the "Suspend Credential" button

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

