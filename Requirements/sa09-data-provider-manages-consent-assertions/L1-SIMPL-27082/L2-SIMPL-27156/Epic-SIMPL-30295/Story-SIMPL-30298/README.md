<!--
key: SIMPL-30298
type: Story
summary: "[UI][IMPROVEMENT] Allow user responsible for contract management to read and update the status of a contract consent assertion"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-30295]
created: 2026-07-17
updated: 2026-12-01
-->

# SIMPL-30298 - [UI][IMPROVEMENT] Allow user responsible for contract management to read and update the status of a contract consent assertion

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-27082](../../../README.md) (L1) › [SIMPL-27156](../../README.md) (L2) › [SIMPL-30295](../README.md) (Epic) › SIMPL-30298 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story extends SIMPL-28599, SIMPL-28602 to allow the CONTRACT_M user to view and update the status of a consent assertion.*

---

**As a**

Data Provider End User who is responsible for managing contract (CONTRACT_M)

**I want**

via UI, view the details of a contract consent assertion and update its status

**So that**

I can manage consent assertions linked to established contracts

**Acceptance Criteria**

1. \[ALL ACs of SIMPL-28599 must extend also to the CONTRACT_M role\]
2. \[ALL ACs of SIMPL-28602 must extend also to the CONTRACT_M role, with an exception below\]
3. \[IMPROVES AC4 of SIMPL-28602\]\
    **GIVEN** that I am an authenticated user without the CONSENT_M role and without the CONTRACT_M role\
    **WHEN** I open the detail page for a contract consent assertion\
    **THEN** I see the "Role Restricted Access" page\
    **AND** a message stating "Access denied. Your role does not grant permission to view this content."
4. **GIVEN** that I am an authenticated user with the CONTRACT_M role\
    **WHEN** I open the detail page for a contract consent assertion\
    **THEN** the button to edit the consent assertion is not visible
5. **GIVEN** that I am an authenticated user with the CONTRACT_M role\
    **AND** the GET /consentAssertions/consentAssertionId returns the URL of the catalogue in the linkedResourceUrl parameter (it may not be present depending on backend configurations, as per SIMPL-30311)\
    **WHEN** I open the detail page for a contract consent assertion\
    **THEN** I see a link "View contracts"
6. **GIVEN** that I am an authenticated user with the CONTRACT_M role\
    **AND** the GET /consentAssertions/consentAssertionId does NOT return the URL of the catalogue in the linkedResourceUrl parameter (it may not be present depending on backend configurations, as per SIMPL-30311)\
    **WHEN** I open the detail page for a contract consent assertion\
    **THEN** I don't see the link "View contracts"
7. **GIVEN** that I am an authenticated user with the CONTRACT_M role\
    **WHEN** I open the detail page for a resource consent assertion\
    **THEN** I see an error stating "you don't have the permissions to see this consent assertion"

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30295 - Data provider manages consent assertions - Improvement](../README.md) (Epic)

