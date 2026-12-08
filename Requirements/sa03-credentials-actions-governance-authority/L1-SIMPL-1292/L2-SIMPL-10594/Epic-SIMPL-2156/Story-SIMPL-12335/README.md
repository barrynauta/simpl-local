<!--
key: SIMPL-12335
type: Story
summary: "[UI][IMPROVEMENT] Participant uploads and installs credentials"
status: Ready for DG Acceptance
priority: Medium
impact_on: Business
to_integrate: "Yes"
parents: [SIMPL-2156]
created: 2025-04-15
updated: 2026-12-01
-->

# SIMPL-12335 - [UI][IMPROVEMENT] Participant uploads and installs credentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-12335 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves SIMPL-5595 to align with the new keypair management UIs*

**As A**

a dataspace participant user with *Tier 2 setup administration* role *(ONBOARDER_M)* in the Participant agent setting page

**I want to**

upload and install new credentials in the participant agent

**So that**

the agent can operate within the dataspace

**Acceptance Criteria:**

1. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **WHEN** I access the participant agent settings page\
    **THEN** I see a prominently placed "Install Credentials" button above the keypair table
2. **GIVEN** that I am on the participant agent settings page\
    **WHEN** I click the "Install Credentials" button\
    **THEN** a modal opens containing the following:
    1. an upload field to select a PEM-encoded credential file
    2. an "Upload Credentials" button
3. **GIVEN** the modal to upload the credentials opens\
    **WHEN** no file is selected or the file is not a valid PEM-encoded credential\
    **THEN** the "Upload Credentials" button is disabled and prevents the upload
4. **GIVEN** that I select a valid credential file\
    **WHEN** I click the "Upload Credentials" button\
    **THEN** the system sends a POST request to the credential installation API with the file contents in the request body
5. **GIVEN** that the credential installation request has been submitted\
    **WHEN** the system is waiting for the API response\
    **THEN** a loading indicator or spinner is shown in the modal
6. **GIVEN** that the API request completes successfully\
    **WHEN** the response is received\
    **THEN** a confirmation message is shown indicating that the credential has been installed in the agent
7. **GIVEN** that the API request completes with errors\
    **WHEN** the response is received\
    **THEN** an error message is shown indicating to try again later
8. **GIVEN** that I am an unauthenticated user \
    **WHEN** I access the participant agent settings page\
    **THEN** I am shown a 401 Unauthorized landing page
9. **GIVEN** that I am a user without the ONBOARDER_M role\
    **WHEN** I access the participant agent settings page\
    **THEN** I am shown a 403 Forbidden landing page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

