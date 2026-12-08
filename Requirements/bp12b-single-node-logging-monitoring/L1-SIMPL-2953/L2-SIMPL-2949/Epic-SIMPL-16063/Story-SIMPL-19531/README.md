<!--
key: SIMPL-19531
type: Story
summary: "[UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when renewing a participant's credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-16063]
created: 2025-10-14
updated: 2026-12-01
-->

# SIMPL-19531 - [UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when renewing a participant's credentials

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-16063](../README.md) (Epic) › SIMPL-19531 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story extends SIMPL-5593, which originally defined the UI for renewing participant credentials. The present improvement introduces the ability to include a “reason” in the UI.*

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, in the Participants Management page, viewing the participant detail information page

**I want to**

provide a mandatory free-text reason when renewing a participant's credentials

**So that**

the renewal action includes a human-readable justification that is passed to the backend API and logged for traceability

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I am viewing the Participant Detail Page in the Dataspace Governance Authority\
    **WHEN** I access the Credentials section for the participant\
    **THEN** I see a "Renew credentials" action available for the active credential row.
2. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the selected participant has an active credential\
    **WHEN** I select the "Renew credentials" action\
    **THEN** a confirmation modal is displayed containing:
    1. A mandatory free-text input field labeled "Reason", with a maximum length of 1024 characters, to describe the justification for the renewal
    2. "Renew" and "Cancel" buttons
3. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the confirmation modal is open\
    **WHEN** I enter text in the reason field\
    **AND** I click on "Renew" button\
    **THEN** the page calls POST /participants/{participantId}/credentials\
    **AND** the request body includes the reason property with the provided text.
4. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the confirmation modal is displayed\
    **WHEN** the Reason text field is empty\
    **THEN** the "Renew" button remains disabled\
    **AND** it becomes enabled only once at least one character is entered in the field.
5. **GIVEN** that the renewal request is successful\
    **WHEN** the API response is received\
    **THEN** the credentials list is refreshed to include the newly issued credential\
    **AND** a success notification is displayed confirming the renewal completion\
    **AND** the called API writes a structured log line to the process output containing the action type, participant identifier, and reason (if provided), so that logs ingestion mechanisms can capture.
6. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I confirm the credential renewal action\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed to the user

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16063 - Governance Authority logs credential actions](../README.md) (Epic)

