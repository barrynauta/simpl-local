<!--
key: SIMPL-14576
type: Story
summary: "[UI] Dataspace Governance Authority views participant credentials"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10592]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14576 - [UI] Dataspace Governance Authority views participant credentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-14576 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, on the Participant Detail Page in the Dataspace Governance Authority agent

**I want**

to view a paginated list of all credentials issued to the selected participant

**So that**

I can inspect each credential's detail

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I access a participant's detail page\
    **THEN** I see a "Credentials" section containing a paginated table of participants' credentials
2. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that the credentials are displayed in the table\
    **THEN** each row includes the following details:
    1. credential id (string) - the credential identifier, bound to the public key contained in the credential,
    2. status (enumeration: VALID, EXPIRED, REVOKED, SUSPENDED) - the status of the credential,
    3. issuance date (timestamp) - the instant in time when the credential is issued by the Dataspace Governance Authority
    4. expiry date (timestamp) - the instant in time when the credentials will expire
    5. last status change date (timestamp) - the instant in time when the last state change of the credential is made
    6. a "Download credential" button
3. **GIVEN** that I am a user with the IATTR_M role\
    **AND** one of the listed credentials is the currently active credential for the participant\
    **THEN** that row displays a visual badge next to the credentialId field\
    **AND** this badge clearly distinguishes the active credential from others
4. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I click the "Download credential" button for a row\
    **THEN** the credential is downloaded in PEM format
5. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that the table contains more credentials than the current page size\
    **WHEN** I navigate to the next or previous page\
    **THEN** the API request reflects the correct pagination parameters\
    **AND** the correct page of credentials is shown

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

