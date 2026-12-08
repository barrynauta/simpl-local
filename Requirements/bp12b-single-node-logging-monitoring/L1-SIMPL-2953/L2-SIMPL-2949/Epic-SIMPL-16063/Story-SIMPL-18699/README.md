<!--
key: SIMPL-18699
type: Story
summary: "[UI][IMPROVEMENT] Dataspace Governance Authority user provides a reason when managing participant-scoped automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-16063]
created: 2025-09-25
updated: 2026-12-01
-->

# SIMPL-18699 - [UI][IMPROVEMENT] Dataspace Governance Authority user provides a reason when managing participant-scoped automatic renewal configuration

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-16063](../README.md) (Epic) › SIMPL-18699 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story extends SIMPL-18291, which originally defined the UI for managing the automatic renewal configuration for a participant. The present improvement introduces the ability to include an optional “reason” field in the same UI.*

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, on a Participant detail page in the Dataspace Governance Authority agent

**I want to**

optionally provide a free-text reason when I create, update, or delete the participant-specific automatic renewal settings

**So that**

every change is accompanied by a human explanation and is logged to the backend APIs

**Acceptance Criteria:**

1. **GIVEN** I am logged in with the IATTR_M role\
    **WHEN** I click a row in the onboarded participants list\
    **THEN** I am redirected to the participant detail page\
    **AND** I see an "Auto-renewal Settings" section (alongside Identity Attributes, Credentials, etc.)\
    **AND** the system retrieves the current configuration by sending a GET request to /participants/{participantId}/automaticRenewal\
    **AND** the section displays either:
    1. the current daysBeforeRenewal value if a configuration exists, or
    2. an empty state if no configuration is found.
2. **GIVEN** I am logged in with the IATTR_M role\
    **AND** no participant-scoped configuration exists for the selected participant\
    **WHEN** I enter a valid daysBeforeRenewal value (integer ≥ 0)\
    **AND** I optionally fill the reason text field (up to 1024 characters)\
    **AND** I click Save\
    **THEN** the system sends a POST request to /participants/{participantId}/automaticRenewal, including the provided values\
    **AND** after the request is successfully processed, the section displays the newly created configuration\
    **AND** a confirmation message informs me that the default auto-renewal setting has been successfully created.
3. **GIVEN** I am logged in with the IATTR_M role\
    **AND** a participant-scoped configuration already exists\
    **WHEN** I update the daysBeforeRenewal value\
    **AND** I optionally fill the reason text field (up to 1024 characters)\
    **AND** I click Save\
    **THEN** the system sends a PUT request to /participants/{participantId}/automaticRenewal, including the updated information\
    **AND** after the update is successfully processed, the section displays the updated configuration\
    **AND** a confirmation message informs me that the change was applied successfully.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16063 - Governance Authority logs credential actions](../README.md) (Epic)

