<!--
key: SIMPL-33863
type: Story
summary: "[API] Governance Authority lists ParticipantCredentials for each Participant"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32437]
created: 2026-09-24
updated: 2026-12-01
-->

# SIMPL-33863 - [API] Governance Authority lists ParticipantCredentials for each Participant

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-32437](../README.md) (Epic) › SIMPL-33863 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of the Dataspace Governance Authority with the Tier 2 identity attributes manager role (IATTR_M)

**I want to**

list, via a paginated API, all the participant credentials of a participant

**so that**

I can review which participant credentials the participant holds

**Acceptance criteria**

1. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the participant identified by participantId exists in the system\
    **AND** the participant has participant credentials\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials\
    **AND** the query parameter participantId is equal to the identifier of that participant\
    **THEN** I receive a 200 OK response\
    **AND** the response body contains a page of the participant's credentials\
    **AND** the response includes the pagination information needed to retrieve the remaining pages.
2. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the participant identified by participantId exists in the system\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials\
    **AND** the query parameter participantId is equal to the identifier of that participant\
    **AND** I specified a search filter (status, issuanceDate, expirationDate) (1)\
    **THEN** I receive a 200 OK response\
    **AND** the response body contains a paginated list with only the participant credentials that match the filter criteria
3. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the participant identified by participantId exists in the system\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials\
    **AND** the query parameter participantId is equal to the identifier of that participant\
    **AND** I specified a sort parameter (status, issuanceDate, expirationDate) (1)\
    **THEN** I receive a 200 OK response\
    **AND** the response body contains a paginated list with participant credentials sorted according to the specified criterion
4. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the participant identified by participantId exists in the system\
    **AND** the participant has no participant credentials\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials\
    **AND** the query parameter participantId is equal to the identifier of that participant\
    **THEN** I receive a 200 OK response\
    **AND** the response body contains an empty page
5. **GIVEN** I am an authenticated user with the IATTR_M role\
    **AND** the participant identified by participantId does not exist in the system\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials\
    **AND** the query parameter participantId is equal to the identifier of that participant\
    **THEN** I receive a 404 Not Found response.
6. **GIVEN** I am an authenticated user without the IATTR_M role\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials\
    **THEN** I receive a 403 Forbidden response\
    **AND** no participant credential is returned.
7. **GIVEN** I am not authenticated\
    **WHEN** I invoke GET /tier1/v2/ssi/participantCredentials\
    **THEN** I receive a 401 Unauthorized response.

(1) Multiple search filters can be applied simultaneously alongside a single sort filter

(2) Update the Tier 1 Gateway configuration to place this endpoint under the RBAC protected URLs

(3) The default order is ascending, and the "-" prefix sorts in descending order,

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32437 - Dataspace Governance Authority - Credentials information on participants (Extension)](../README.md) (Epic)

