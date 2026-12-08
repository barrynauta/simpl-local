<!--
key: SIMPL-12892
type: Story
summary: "[UI][IMPROVEMENT] Participant imports public/private keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2235]
created: 2025-05-05
updated: 2026-12-01
-->

# SIMPL-12892 - [UI][IMPROVEMENT] Participant imports public/private keypair

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2235](../README.md) (Epic) › SIMPL-12892 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves SIMPL-5511 to align with the new keypair management UIs*

**As a**

participant user of an onboarded participant with the *Tier 2 setup administration (ONBOARDER_M)* role, on the participant agent settings page

**I want to**

import a previously generated public/private keypair into the agent

**So that**

I can use it for future credential operations

**Acceptance Criteria:**

1. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **WHEN** I access the participant agent settings page\
    **THEN** I see a contextual "New Keypair" button near the keypair list or section\
    **AND** when I click it, I see two options: "Generate new" and "Import new"
2. **GIVEN** that I am on the participant agent settings page\
    **WHEN** I click the "New Keypair" button\
    **AND** then select "Import new"\
    **THEN** a modal opens containing the following: an input field labelled "Name" to specify a human-readable name for the keypair, two text areas for pasting the PEM-formatted public and private keys, and an "Import" button
3. **GIVEN** that one or more of the following is missing or invalid: the name field is empty, or either key is not provided\
    **WHEN** I click the "Import" button\
    **THEN** the modal displays a validation error message indicating what needs to be corrected
4. **GIVEN** that I provide a valid name, a valid PEM-formatted public key, and a valid PEM-formatted private key\
    **WHEN** I click the "Import" button\
    **THEN** the system sends a POST request to the keypair import API with the name, public key, and private key in the request body
5. **GIVEN** that I have submitted valid input and the import request is in progress\
    **WHEN** the system is waiting for the API response\
    **THEN** a loading indicator or spinner is shown in the modal
6. **GIVEN** that the API request completes successfully\
    **WHEN** the response is received\
    **THEN** a confirmation message is shown indicating that the keypair has been imported and stored in the agent
7. **GIVEN** that the keypair was successfully imported\
    **WHEN** I close the modal\
    **THEN** the newly imported keypair appears immediately in the keypair list on the settings page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2235 - Approved applicant participant - store already created private/public keypair - UI](../README.md) (Epic)

