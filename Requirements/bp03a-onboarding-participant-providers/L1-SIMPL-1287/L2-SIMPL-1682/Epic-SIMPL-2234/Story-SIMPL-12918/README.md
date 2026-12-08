<!--
key: SIMPL-12918
type: Story
summary: "[UI][IMPROVEMENT] Participant generating a new public/private keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2234]
created: 2025-05-05
updated: 2026-12-01
-->

# SIMPL-12918 - [UI][IMPROVEMENT] Participant generating a new public/private keypair

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2234](../README.md) (Epic) › SIMPL-12918 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves* SIMPL-5509 *to align with the new keypair management UIs*

**As a**

participant user of an onboarded participant with the Tier 2 setup administration (ONBOARDER_M) role, on the participant agent settings page

**I want to**

generate a new public/private keypair and store it in my agent

**So that**

I can use it in future credential operations

**Acceptance Criteria:**

1. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **WHEN** I access the participant agent settings page\
    **THEN** I see a contextual "New Keypair" button near the keypair list or section\
    **AND** when I click it, I see two options: "Generate new" and "Import new"
2. **GIVEN** that I am on the participant agent settings page\
    **WHEN** I click the "New Keypair" button\
    **AND** then select "Generate new"\
    **THEN** a modal opens including the following: an input field labelled "Name" to specify a human-readable name for the new keypair, a brief explanation such as: “A new public/private keypair will be generated and stored in the agent”, and a "Generate" button
3. **GIVEN** that the "Name" field in the modal is empty\
    **WHEN** the modal is displayed\
    **THEN** the "Generate" button is disabled\
    **AND** the user cannot submit the form until a non-empty value is provided in the "Name" field\
    **AND** if the user leaves the field after focusing it, the field is visually marked as invalid to indicate that the name is required.
4. **GIVEN** that I provide a non-empty value in the "Name" field\
    **WHEN** I click the "Generate" button\
    **THEN** the system sends a POST request to the keypair generation API endpoint, including the provided name in the request body
5. **GIVEN** that the keypair is successfully generated and the API request returns a successful response\
    **WHEN** the response is received by the UI\
    **THEN** a confirmation message is shown indicating that the keypair has been created and stored in the agent
6. **GIVEN** that the keypair is successfully created\
    **WHEN** I close the modal\
    **THEN** the newly created keypair appears immediately in the keypair list on the settings page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2234 - Approved applicant participant - create private/public keypair - UI](../README.md) (Epic)

