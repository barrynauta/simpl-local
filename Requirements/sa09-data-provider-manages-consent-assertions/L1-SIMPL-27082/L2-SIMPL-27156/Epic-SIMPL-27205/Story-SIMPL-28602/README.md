<!--
key: SIMPL-28602
type: Story
summary: "[UI] Data provider shows the details of a consent assertion"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27205]
created: 2026-06-05
updated: 2026-12-01
-->

# SIMPL-28602 - [UI] Data provider shows the details of a consent assertion

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-27082](../../../README.md) (L1) › [SIMPL-27156](../../README.md) (L2) › [SIMPL-27205](../README.md) (Epic) › SIMPL-28602 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This page will show both resource consent assertions and contract consent assertions. The main difference between the two is that:*

- *the RESOURCE consent assertion will contain only one party of type provider that is not notified on status change.*
- *the CONTRACT consent assertion will contain two party, one provider and one consumer. Only the consumer is notified on status change.*

*For a detailed overview on the relationship between an assertion and its parties, see also "Important notes on party design" in SIMPL-27234.*

---

**As a**

Simpl-Open End User responsible with the Consent Manager (CONSENT_M) role, responsible for managing consent assertions

**I want to**

via UI, view the details of a consent assertion

**so that**

I can have a complete overview of the assertion, including parties involved and its status

**Acceptance Criteria**

1. **GIVEN** I am logged in with the CONSENT_M role\
    **WHEN** I open the detail page for a consent assertion\
    **THEN** I see\
      the title of the assertion\
      the type of the assertion\
      the description of the assertion\
      a metadata section that allows seeing existing metadata \
      the assertion status\
      a button to update the assertion status (see SIMPL-28599 for behaviour)\
      the creation and update timestamps of the assertion\
      a table showing the list of parties involved in the assertion, showing for each party\
        a "Type" column that shows the party type (CONSUMER or PROVIDER)\
        a "Participant ID" column showing the ID of the participant\
        a "Notified on status change" column showing if the participant must be notified upon assertion status change\
    a "Edit" button
2. **GIVEN** that I am logged in with the CONSENT_M role\
    **WHEN** I click on the Edit button\
    **THEN** I am redirected to the consent assertion update page
3. **GIVEN** that I am logged in with the CONSENT_M role\
    **WHEN** the detail page for a consent assertion\
    **AND** there is no assertion with the ID provided in the URL\
    **THEN** I see a 404 error page
4. **GIVEN** that I am an authenticated user without the CONSENT_M role\
    **WHEN** I open the detail page for a consent assertion\
    **THEN** I see the "Role Restricted Access" page\
    **AND** a message stating "Access denied. Your role does not grant permission to view this content."
5. **GIVEN** that I am not logged in\
    **WHEN** I open the detail page for a consent assertion\
    **THEN** I am redirected to the agent login page
6. **GIVEN** that I am logged in with the CONSENT_M role\
    **AND** the participant agent is not fully onboarded (note. GET tier1/v2/participant API of the authentication provider component returns an empty participant ID or a 404)\
    **WHEN** I open the detail page for a consent assertion\
    **THEN** I am redirected to a new error page\
    **AND** I see a message stating *"The Simpl-Open agent is not fully onboarded. Complete the onboarding of the agent to create the consent assertions"*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27205 - Data Provider consults and updates consent assertions](../README.md) (Epic)

