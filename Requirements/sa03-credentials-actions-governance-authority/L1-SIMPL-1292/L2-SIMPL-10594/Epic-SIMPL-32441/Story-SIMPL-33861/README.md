<!--
key: SIMPL-33861
type: Story
summary: "[API] Participant lists ParticipantCredentials"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32441]
created: 2026-09-24
updated: 2026-12-01
-->

# SIMPL-33861 - [API] Participant lists ParticipantCredentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-32441](../README.md) (Epic) › SIMPL-33861 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open User with the onboarder management role (ONBOARDER_M) with access to my own agent configuration

**I want to**

list, via a paginated API, all the participant credentials of my participant

**so that**

I have a clear overview of the Participant Credentials issued for my keypair and can check their status

**Acceptance criteria**

1. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** the participant has participant credentials\
    **WHEN** I invoke GET /tier1/v2/participant/participantCredentials\
    **THEN** I receive a 200 OK response\
    **AND** the response body contains a page of participant credentials\
    **AND** the response includes the pagination information needed to retrieve the remaining pages.
2. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I invoke GET /tier1/v2/participant/participantCredentials\
    **AND** I specified a search filter (status, issuanceDate, expirationDate, keyPairId) (1)\
    **THEN** I receive a 200 OK response\
    **AND** the response body contains a paginated list with only the participant credentials that match the filter criteria
3. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I invoke GET /tier1/v2/participant/participantCredentials\
    **AND** I specified a sort parameter (status, issuanceDate, expirationDate) (1)\
    **THEN** I receive a 200 OK response\
    **AND** the response body contains a paginated list with participant credentials sorted according to the specified criterion
4. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** the participant has no participant credentials\
    **WHEN** I invoke GET /tier1/v2/participant/participantCredentials\
    **THEN** I receive a 200 OK response\
    **AND** the response body contains an empty page.
5. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I invoke GET /tier1/v2/participant/participantCredentials\
    **AND** invalid input data are provided\
    **THEN** I receive a 400 Bad request response
6. **GIVEN** I am an authenticated user without the ONBOARDER_M role\
    **WHEN** I invoke GET /tier1/v2/participant/participantCredentials\
    **THEN** I receive a 403 Forbidden response\
    **AND** no participant credential is returned.
7. **GIVEN** I am not authenticated\
    **WHEN** I invoke GET /tier1/v2/participant/participantCred entials\
    **THEN** I receive a 401 Unauthorized response.

(1) Multiple search filters can be applied simultaneously alongside a single sort filter.

(2) Update the Tier 1 Gateway configuration to place this endpoint under the RBAC protected URLs

(3) The default order is ascending, and the "-" prefix sorts in descending order,

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32441 - Participant - Installed credentials status (Extension)](../README.md) (Epic)

