<!--
key: SIMPL-33285
type: Story
summary: "[API] Governance authority update a bitstring status list"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-32439]
created: 2026-09-14
updated: 2026-12-01
-->

# SIMPL-33285 - [API] Governance authority update a bitstring status list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-32439](../README.md) (Epic) › SIMPL-33285 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** dataspace agent component within the Governance Authority

**I want to** update a bitstring status list

**So that** the lifecycle state (such as validity or revocation) of a verifiable credential is kept up to date

**Acceptance Criteria**

1. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **WHEN** I send a PATCH /tier1/v2/ssi/statusLists/{statusListId}/bits/{bitIndex} request \
    **AND** the body of the request contains the new bit value (boolean true)\
    **AND** the bitstring status list purpose is revocation or refresh\
    **AND** the bit value in the encoded list is false (i.e. the credential has not already been revoked or refreshed)\
    **THEN** I receive a 200 OK response\
    **AND** the bitstring status list is updated\
    **AND** the credential is revoked or refreshed
2. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **WHEN** I send a PATCH /tier1/v2/ssi/statusLists/{statusListId}/bits/{bitIndex} request \
    **AND** the body of the request contains the new bit value (boolean true or false)\
    **AND** the bitstring status list purpose is revocation or refresh\
    **AND** the bit value in the encoded list is true (i.e. the credential has already been revoked or refreshed)\
    **THEN** I receive a 409 Conflict response
3. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **WHEN** I send a PATCH /tier1/v2/ssi/statusLists/{statusListId}/bits/{bitIndex} request \
    **AND** the body of the request contains the new bit value (boolean true or false)\
    **AND** the bitstring status list purpose is suspension\
    **AND** the bit value in the encoded list is false or true\
    **THEN** I receive a 200 OK response\
    **AND** the bitstring status list is updated (the bit is flipped)\
    **AND** the credential is suspended or unsuspended
4. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **WHEN** I send a PATCH /tier1/v2/ssi/statusLists/{statusListId}/bits/{bitIndex} request \
    **AND** the specified status list ID does not exist\
    **THEN** I receive a 404 Not Found response
5. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **WHEN** I send a PATCH /tier1/v2/ssi/statusLists/{statusListId}/bits/{bitIndex} request \
    **AND** the specified bit index does not exist\
    **THEN** I receive a 404 Not Found response
6. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **WHEN** I send a PATCH /tier1/v2/ssi/statusLists/{statusListId}/bits/{bitIndex} request\
    **AND** the request body is malformed\
    **THEN** I receive a 400 Bad Request response

(1) Update the Tier 1 Gateway configuration to place this endpoint under the denied URLs

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32439 - Dataspace Governance Authority - Actions on participant's credentials (Extension)](../README.md) (Epic)

