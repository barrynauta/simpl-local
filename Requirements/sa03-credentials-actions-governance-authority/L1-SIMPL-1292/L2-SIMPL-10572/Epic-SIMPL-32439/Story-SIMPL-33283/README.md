<!--
key: SIMPL-33283
type: Story
summary: "[API] Governance authority lists the bitstring status lists"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-32439]
created: 2026-09-14
updated: 2026-12-01
-->

# SIMPL-33283 - [API] Governance authority lists the bitstring status lists

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-32439](../README.md) (Epic) › SIMPL-33283 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority user with the Tier 2 Manager role (T2IAA_M)

**I want to** list and search bitstring status lists with filtering options

**So that** I can locate the correct status list based on its purpose

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with T2IAA_M role\
    **WHEN** I send a GET /tier1/v2/ssi/statusLists\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of bitstring status lists
2. **GIVEN** I am an authenticated user with T2IAA_M role\
    **WHEN** I send a GET /tier1/v2/ssi/statusLists\
    **AND** I specified a statusPurpose search filter (refresh, revocation, suspension) (1)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of bitstring status lists that match the filter criteria
3. **GIVEN** I am an authenticated user with T2IAA_M role\
    **WHEN** I send a GET /tier1/v2/ssi/statusLists\
    **AND** I specified a statusPurpose search filter (refresh, revocation, suspension) (1)\
    **AND** the filter does not match any registered bitstring status list\
    **THEN** I receive a 200 OK response\
    **AND** I receive an empty paginated list
4. **GIVEN** I am an authenticated user with T2IAA_M role\
    **WHEN** I send a GET /tier1/v2/ssi/statusLists\
    **AND** I specify a sort parameter (creationTimestamp, updateTimestamp, statusPurpose) (1) (3)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of bitstring status lists sorted according to the specified criterion
5. **GIVEN** I am an authenticated user with the T2IAA_M role\
    **WHEN** I send a GET /tier1/v2/ssi/statusLists\
    **AND** the request is malformed\
    **THEN** I receive a 400 Bad Request response
6. **GIVEN** I am an unauthenticated user \
    **WHEN** I send a GET /tier1/v2/ssi/statusLists\
    **THEN** I receive a 401 Unauthorized response
7. **GIVEN** I am an authenticated user without the T2IAA_M role\
    **WHEN** I send a GET /tier1/v2/ssi/statusLists\
    **THEN** I receive a 403 Forbidden response

(1) Multiple filters can be applied simultaneously

(2) Update the Tier 1 Gateway configuration to place this endpoint under the RBAC protected URLs

(3) The default order is ascending, and the "-" prefix sorts in descending order,

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32439 - Dataspace Governance Authority - Actions on participant's credentials (Extension)](../README.md) (Epic)

