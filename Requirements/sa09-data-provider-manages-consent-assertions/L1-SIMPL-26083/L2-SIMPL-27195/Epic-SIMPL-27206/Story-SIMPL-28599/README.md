<!--
key: SIMPL-28599
type: Story
summary: "[UI] Data Provider updates consent assertion status from consent assertion details page"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27206]
created: 2026-06-05
updated: 2026-12-01
-->

# SIMPL-28599 - [UI] Data Provider updates consent assertion status from consent assertion details page

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-26083](../../../README.md) (L1) › [SIMPL-27195](../../README.md) (L2) › [SIMPL-27206](../README.md) (Epic) › SIMPL-28599 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story describes only the status change action. The rest of the page is described in SIMPL-28602.*

---

**As a**

Simpl-Open End User responsible with the Consent Manager (CONSENT_M) role, responsible for managing consent assertions

**I want to**

via UI, update the status of a consent assertion from the consent assertion details page

**So that**

the consent status of assertions accurately reflects the current consent basis for the linked data resources

**Acceptance Criteria**

1. **GIVEN** that I am logged in with CONSENT_M role\
    **WHEN** I open the detail page for a consent assertion\
    **AND** the assertion is in ACTIVE status\
    **THEN** I see a button that allows me to withdraw the consent assertion
2. **GIVEN** that I am logged in with CONSENT_M role\
    **WHEN** I open the detail page for a consent assertion\
    **AND** the assertion is in WITHDRAWN status\
    **THEN** I see a button that allows me to Activate the consent assertion
3. **GIVEN** that I am logged in with CONSENT_M role\
    **WHEN** I click on the button to activate a consent assertion\
    **THEN** I see a pop-up window asking for the reason of activation
4. **GIVEN** that I am logged in with CONSENT_M role\
    **WHEN** I click on the button to withdraw a consent assertion\
    **THEN** I see a pop-up window asking for the reason of withdrawal
5. **GIVEN** that I am logged in with CONSENT_M role\
    **WHEN** I fill the reason of activation (min 3, max 1024 characters, the length validation will exclude whitespaces before and after the user input))\
    **THEN** the Activate button is enabled
6. **GIVEN** that I am logged in with CONSENT_M role\
    **WHEN** I fill the reason of withdrawal (min 3, max 1024 characters, the length validation will exclude whitespaces before and after the user input))\
    **THEN** the Withdraw button is enabled
7. **GIVEN** that I am logged in with CONSENT_M role\
    **AND** I clicked on the button to withdraw a consent assertion\
    **AND** the consent assertion status is still ACTIVE at the time of confirmation, matching the status at the initial fetch\
    **WHEN** I click on the button to confirm the withdrawal\
    **THEN** a pop-up stating that the operation comleted succesfully appears\
    **AND** the new status is displayed
8. **GIVEN** that I am logged in with CONSENT_M role\
    **AND** I clicked on the button to activate a consent assertion\
    **AND** the consent assertion status is still WITHDRAWN at the time of confirmation, matching the status at the initial fetch\
    **WHEN** I click on the button to confirm the activation\
    **THEN** a pop-up stating that the operation completed succesfully appears\
    **AND** the new status is displayed
9. **GIVEN** that I am logged in with CONSENT_M role\
    **AND** I clicked on the button to activate a consent assertion\
    **AND** the consent assertion status is no longer WITHDRAWN at the time of confirmation\
    **WHEN** I click on the button to confirm the activation\
    **THEN** an error is shown, saying that "The status of the assertion has changed, please refresh the page"
10. **GIVEN** that I am logged in with CONSENT_M role\
    **AND** I clicked on the button to withdraw a consent assertion\
    **AND** the consent assertion status is no longer ACTIVE at the time of confirmation\
    **WHEN** I click on the button to confirm the withdrawal\
    **THEN** an error is shown, saying that "The status of the assertion has changed, please refresh the page"
11. **GIVEN** that I am logged in with CONSENT_M role\
    **WHEN** I click on the button to update the status of a consent assertion\
    **AND** a technical error occurs (network or 5XX backend error)\
    **THEN** I see a popup that tells that says "Operation failed. Please try again later"

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27206 - Data Provider withdraws and reactivates consent assertions](../README.md) (Epic)

