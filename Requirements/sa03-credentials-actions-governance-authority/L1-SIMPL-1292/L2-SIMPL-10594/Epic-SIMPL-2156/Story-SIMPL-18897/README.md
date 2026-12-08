<!--
key: SIMPL-18897
type: Story
summary: "[UI] Participant configures automatic credential renewal in the agent settings page"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-10-02
updated: 2026-12-01
-->

# SIMPL-18897 - [UI] Participant configures automatic credential renewal in the agent settings page

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-18897 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

dataspace participant user with Tier 2 setup administration role (ONBOARDER_M) on the Participant agent settings page

**I want to**

via a UI, view and control whether automatic credential renewal is enabled for my participant

**So that**

I can decide if my participant agent should auto-install new valid credentials issued by the Dataspace Governance Authority

**Acceptance Criteria:**

1. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **WHEN** I access the participant agent settings page\
    **THEN** a checkbox labelled "Enable automatic credential renewal" is displayed above the keypair table\
    **AND** its state (checked/unchecked) is retrieved from GET /tier1/v2/automaticRenewal (set: true = checked, set: false = unchecked).
2. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** that I am on the participant agent settings page\
    **WHEN** I check the "Enable automatic credential renewal" checkbox\
    **AND** the page invokes PATCH /tier1/v2/automaticRenewal with body { "set": true }\
    **AND** the API call succeeds\
    **THEN** the checkbox is checked
3. **GIVEN** that I am logged in with the ONBOARDER_M role\
    **AND** that I am on the participant agent settings page\
    **WHEN** I uncheck the "Enable automatic credential renewal" checkbox\
    **AND** the page invokes PATCH /tier1/v2/automaticRenewal with body { "set": false }\
    **THEN** the API call succeeds\
    **AND** the checkbox is unchecked.
4. **GIVEN** I am logged in with the ONBOARDER_M role\
    **AND** that I am on the participant agent settings page\
    **AND** I toggle  the "Enable automatic credential renewal" checkbox\
    **WHEN** the PATCH call fails\
    **THEN** the UI displays an error notification\
    **AND** the checkbox reverts to its previous state.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

