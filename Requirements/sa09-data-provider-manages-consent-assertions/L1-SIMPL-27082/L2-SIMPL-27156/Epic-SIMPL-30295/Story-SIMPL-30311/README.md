<!--
key: SIMPL-30311
type: Story
summary: "[API][IMPROVEMENT] User responsible for managing contracts gets contract UI filter url in a contract consent assertion"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-30295]
created: 2026-07-17
updated: 2026-12-01
-->

# SIMPL-30311 - [API][IMPROVEMENT] User responsible for managing contracts gets contract UI filter url in a contract consent assertion

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-27082](../../../README.md) (L1) › [SIMPL-27156](../../README.md) (L2) › [SIMPL-30295](../README.md) (Epic) › SIMPL-30311 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This US improves task SIMPL-28594 and SIMPL-28595 in such a way that contract consent assertions will include a link to the contract UI, which will show a prefiltered list with the only contract linked to the assertion.*

---

**As a**

Data Provider End User who is responsible for managing contracts (CONTRACT_M)

**I want**

via API, obtain a direct link from a consent assertion to the related contract in the contract manager

**So that**

I can quickly navigate to the contract linked to a contract consent assertion without having to manually search for it in the contract UI

**Acceptance Criteria**

1. \[IMPROVES AC1 of SIMPL-28594\] \
    **GIVEN** I am an authenticated user with CONTRACT_M role or CONSENT_M role\
    **AND** the contract UI template URL is configured in the application configuration of the consent manager backend component\
    **WHEN** I send a GET /tier1/v1/consentAssertions API request\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of consent assertions\
    **AND** in addition to the parameters already listed, each assertion contains a linkedResourceUrl field with a URL of the contract UI
2. \[IMPROVES AC1 of SIMPL-28595\]\
    **GIVEN** I am an authenticated user with the CONTRACT_M role or CONSENT_M role\
    **AND** the contract UI template URL is configured in the application configuration of the consent manager backend component\
    **AND** a consent assertion has been created in the past\
    **WHEN** I GET /tier1/v1/consentAssertions/{consentAssertionId} on that assertion\
    **THEN** I receive a 200 Ok response\
    **AND** in addition to the parameters already listed, the response also contains a linkedResourceUrl field with a URL of the contract UI
3. The documentation of the consent management backend component must include a dedicated configuration that allows to configure a contractUrlTemplate parameter in the format of "https://example.com?contractConsentAssertionId=%s, where %s will be replaced with the consent assertion id.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30295 - Data provider manages consent assertions - Improvement](../README.md) (Epic)

