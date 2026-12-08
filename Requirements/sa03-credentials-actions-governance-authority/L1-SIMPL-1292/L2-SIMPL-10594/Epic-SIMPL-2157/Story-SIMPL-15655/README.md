<!--
key: SIMPL-15655
type: Story
summary: "[UI] Participant views keypair details from the list"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-07-15
updated: 2026-12-01
-->

# SIMPL-15655 - [UI] Participant views keypair details from the list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-15655 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 setup administration (ONBOARDER_M) role, on the participant agent settings page with an active credential (onboarding completed)

**I want to**

be able to navigate  from the list of keypairs to the detailed view of a keypair

**So that**

I can inspect the keypair's information and the credentials associated with it

**Acceptance Criteria:**

1. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **WHEN** I am viewing the keypair list on the participant agent settings page\
    **THEN** each row in the keypair table has the action of opening the corresponding keypair's detail view
2. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **WHEN** I use the action on a certain row to open the keypair's detailed view\
    **THEN** I am redirected to the keypair detail view\
    **AND** I can see the following information and sections:
    1. the name of the keypair
    2. the creation date of the keypair
    3. a button to export a CSR generated from that keypair
    4. a "Credentials" section showing a list of credentials bound to the keypair
3. **GIVEN** that the keypair has credentials bound to it\
    **WHEN** I view the "Credentials" section in the detail view\
    **THEN** each row in the credentials table contains:
    1. the status of the credential (VALID, EXPIRED, REVOKED, SUSPENDED)
    2. the issuance date of the credential
    3. the expiry date of the credential
4. **GIVEN** that the keypair is the one used for the currently installed credential\
    **WHEN** I view the "Credentials" section\
    **THEN** the credential that is currently installed is clearly marked with a visual indicator
5. **GIVEN** that I am an unauthenticated user\
    **WHEN** I attempt to access a keypair detail view directly\
    **THEN** I am shown a 401 Unauthorized landing page
6. **GIVEN** that I am a user without the ONBOARDER_M role\
    **WHEN** I attempt to access a keypair detail view directly\
    **THEN** I am shown a 403 Forbidden landing page
7. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** I input an invalid keypair ID format in the URL (e.g., not a valid identifier)\
    **WHEN** I attempt to access the keypair detail view\
    **THEN** I am shown a 400 Bad Request landing page
8. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** I input a valid keypair ID that does not correspond to any known keypair\
    **WHEN** I attempt to access the keypair detail view\
    **THEN** I am shown a 404 Not Found landing page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

