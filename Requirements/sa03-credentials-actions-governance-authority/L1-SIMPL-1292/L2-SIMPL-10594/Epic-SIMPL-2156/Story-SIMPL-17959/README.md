<!--
key: SIMPL-17959
type: Story
summary: "[UI][REFACTOR] Participant uploads and installs credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-09-08
updated: 2026-12-01
-->

# SIMPL-17959 - [UI][REFACTOR] Participant uploads and installs credentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-17959 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story refactors the API endpoint called by the page functionality using the v2 endpoint*

**As a**

a dataspace participant user with Tier 2 setup administration role (ONBOARDER_M) in the Participant agent settings page

**I want to**

via a UI, upload and install new credentials in the participant agent

**So that**

the agent can operate within the dataspace

**Acceptance Criteria:**

1. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **WHEN** I access the participant agent settings page\
    **THEN** I see an "Install Credentials" button above the keypair table
2. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** that I am on the participant agent settings page\
    **WHEN** I click the "Install Credentials" button\
    **THEN** a modal opens containing:
    1. an upload field to select a PEM-encoded credential file
    2. an "Upload Credentials" button
3. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** that I am on the participant agent settings page\
    **AND** the modal to upload the credentials opens\
    **WHEN** no file is selected OR the file is not a valid PEM-encoded credential\
    **THEN** the "Upload Credentials" button is disabled and prevents the upload
4. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** that I am on the participant agent settings page\
    **AND** the modal to upload the credentials opens\
    **WHEN** I select a valid credential file\
    **AND** I click the "Upload Credentials" button\
    **THEN** the page invokes POST tier1/v2/credentials with the file contents in the request body (PEM file)
5. **GIVEN** I am logged in with ONBOARDER_M\
    **AND** that I am on the participant agent settings page\
    **AND** the modal to upload the credentials opens\
    WHEN I select a file not containing a credential (e.g. empty txt file)\
    AND I click the "Upload Credentials" button\
    **THEN** the page invokes POST tier1/v2/credentials with the file contents in the request body\
    **AND** the page displays an error message

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

