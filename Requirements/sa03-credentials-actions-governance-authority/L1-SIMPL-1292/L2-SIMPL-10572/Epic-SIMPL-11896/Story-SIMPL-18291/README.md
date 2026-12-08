<!--
key: SIMPL-18291
type: Story
summary: "[UI] Dataspace Governance Authority user manages participant-scoped automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11896]
created: 2025-09-12
updated: 2026-12-01
-->

# SIMPL-18291 - [UI] Dataspace Governance Authority user manages participant-scoped automatic renewal configuration

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11896](../README.md) (Epic) › SIMPL-18291 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, on a Participant detail page in the Dataspace Governance Authority agent

**I want to**

via a UI, enable or disable automatic credential renewal for a specific participant, optionally override the default renewal settings, and save or reset the participant’s configuration

**So that**

I can control whether the participant’s credentials auto-renew, and whether the default dataspace settings or a participant-specific schedule applies

**Acceptance Criteria:**

1. **GIVEN** I am logged in with the IATTR_M role\
    **WHEN** I click a row in the onboarded participants list\
    **THEN** I am redirected to the participant detail page\
    **AND** I see an "Auto-renewal Settings" section alongside Identity Attributes and Credentials.
2. **GIVEN** the "Auto-renewal Settings" section loads for a participant\
    **AND** the section initialises\
    **WHEN** the page invokes GET /tier1/v2/participants/ {participantId}/automaticRenewal\
    **AND** the response is 200 OK\
    **THEN** the "Enable auto-renewal" toggle is ON\
    **AND** the "Use default settings" toggle and numeric field for daysBeforeRenewal reflect the returned values\
    **AND** the Save and Reset buttons are disabled until a change is made.
3. **GIVEN** the "Auto-renewal Settings" section loads for a participant\
    **AND** the section initialises\
    **WHEN** the page invokes GET /tier1/v2/participants/{participantId}/automaticRenewal\
    **AND** the response is 404 Not Found\
    **THEN** the "Enable auto-renewal" toggle is OFF\
    **AND** the "Use default settings" toggle and input fields are hidden\
    **AND** the Save and Reset buttons are disabled until a change is made.
4. **GIVEN** I am logged in with the IATTR_M role\
    **AND** I view a participant with auto-renewal disabled\
    **WHEN** I toggle "Enable auto-renewal" ON\
    **THEN** no API call is performed immediately\
    **AND** I can select to use the default settings\
    **OR** to input a numeric value for the number of days before renewal.
5. **GIVEN** I am logged in with the IATTR_M role\
    **AND** a participant-scoped configuration exists\
    **WHEN** I toggle "Enable auto-renewal" OFF\
    **THEN** no API call is performed immediately\
    **AND** the Save and Reset buttons become enabled.
6. **GIVEN** I am logged in with the IATTR_M role\
    **AND** "Enable auto-renewal" is ON\
    **WHEN** I toggle "Use default settings" ON\
    **THEN** the numeric input for daysBeforeRenewal becomes disabled\
    **AND** the Save and Reset buttons become enabled.
7. **GIVEN** I am logged in with the IATTR_M role\
    **AND** "Enable auto-renewal" is ON\
    **AND** I toggle "Use default settings" OFF\
    **THEN** the numeric input for daysBeforeRenewal becomes editable, allowing me to override the default\
    **AND** the Save and Reset buttons become enabled.
8. **GIVEN** I am logged in with the IATTR_M role\
    **AND** "Use default settings" is OFF\
    **WHEN** I modify daysBeforeRenewal (integer ≥ 0)\
    **THEN** the Save and Reset buttons become enabled\
    **AND** no API call is performed immediately.
9. **GIVEN** I am logged in with the IATTR_M role\
    **AND** one or more changes have been made (Enable auto-renewal, Use default, or daysBeforeRenewal value)\
    **AND** "Enable auto-renewal" is ON\
    **AND** a participant configuration does not exist\
    **WHEN** I click Save\
    **THEN** the page invokes POST /tier1/v2/participants/{participantId}/automaticRenewal\
    **AND** the system persists all the changes
10. **GIVEN** I am logged in with the IATTR_M role\
    **AND** one or more changes have been made (Enable auto-renewal, Use default, or daysBeforeRenewal value)\
    **AND** "Enable auto-renewal" is ON\
    **AND** a participant configuration esists\
    **WHEN** I click Save\
    **THEN** the page invokes PUT /tier1/v2/participants/{participantId}/automaticRenewal\
    **AND** the system persists all the changes
11. **GIVEN** I am logged in with the IATTR_M role\
    **AND** one or more changes have been made (Enable auto-renewal, Use default, or daysBeforeRenewal value)\
    **AND** "Enable auto-renewal" is OFF\
    **WHEN** I click Save\
    **THEN** the page invokes DELETE /tier1/v2/participants/ {participantId}/automaticRenewal\
    **AND** the system deletes the configuration for the specified participant from the system\
    **AND** automatic renewal is no longer enabled for the specified participant
12. **GIVEN** I am logged in with the IATTR_M role\
    **AND** a configuration exists\
    **AND** I changed one or more values, but haven’t saved\
    **WHEN** I click Reset\
    **THEN** all fields and toggles revert to the last version retrieved from the API\
    **AND** no request is sent to the backend.
13. **GIVEN** I am logged in with the IATTR_M role\
    **WHEN** an error occurs during any save operation (create, update, delete)\
    **THEN** an error alert appears\
    **AND** the previous UI state is restored.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11896 - Dataspace Governance Authority - Setting up auto renewal policy for credentials](../README.md) (Epic)

