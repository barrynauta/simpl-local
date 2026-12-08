<!--
key: SIMPL-14582
type: Story
summary: "[UI] Dataspace Governance Authority manages credentials from the table"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10592]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14582 - [UI] Dataspace Governance Authority manages credentials from the table

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-14582 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, in the "Credentials" section on the Participant Detail Page in the Dataspace Governance Authority agent

**I want to**

have contextual actions available on each credential row in the credentials table

**So that**

I can manage the lifecycle of each credential

Acceptance Criteria:

1. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I access the credentials table in the participant detail page\
    **THEN** each credential row includes an "Actions" menu or button group\
    **AND** this includes the following operations:
    1. "Revoke credential"
    2. "Suspend credential" if the status is VALID
    3. "Reactivate credential" if the status is SUSPENDED
2. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I select "Revoke credential"\
    **WHEN** I confirm the operation\
    **THEN** the page is calling the PATCH /credentials/{credentialId} API call \
    **AND** the credential status is changed to REVOKED \
    **AND** the credential row updates to reflect the new status\
    **AND** the respective participant cannot continue operating in the dataspace
3. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I select "Suspend credential" on a VALID credential\
    **WHEN** I confirm the operation\
    **THEN** the page is calling the PATCH /credentials/{credentialId} API call \
    **AND** the credential status is changed to SUSPENDED \
    **AND** the credential row updates accordingly\
    **AND** the operations of the respective participant in the dataspace are temporarily suspended until its credentials are re-activated or renewed
4. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I select "Reactivate credential" on a SUSPENDED credential\
    **WHEN** I confirm the operation\
    **THEN** the page is calling the PATCH /credentials/{credentialId} API call \
    **AND** the credential status is changed back to VALID \
    **AND** the credential row updates accordingly\
    **AND** the respective participant can continue operating in the dataspace
5. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I attempt to revoke a credential\
    **AND** the selected credential is currently the one in use by the participant\
    **WHEN** I confirm the action\
    **THEN** the system first displays a warning alert stating:\
    "You are about to revoke an active credential from an organisation. This will prevent the organisation from operating again inside the dataspace using these credentials. Do you wish to proceed?"\
    **AND** I must explicitly acknowledge this warning before the action proceeds
6. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I attempt to suspend a credential\
    **AND** the selected credential is currently the one in use by the participant\
    **WHEN** I confirm the action\
    **THEN** the system first displays a warning alert stating:\
    "You are about to suspend an active credential from an organisation. This will temporarily prevent the organisation from operating again inside the dataspace using these credentials until they are reactivated. Do you wish to proceed?"\
    **AND** I must explicitly acknowledge this warning before the action proceeds
7. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I attempt to re-activate a suspended credential\
    **AND** the selected credential is currently the one in use by the participant\
    **WHEN** I confirm the action\
    **THEN** the system first displays a warning alert stating:\
    "You are about to reactivate a credential from an organisation. This will allow the organisation to continue operating inside the dataspace. Do you wish to proceed?"\
    **AND** I must explicitly acknowledge this warning before the action proceeds

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

