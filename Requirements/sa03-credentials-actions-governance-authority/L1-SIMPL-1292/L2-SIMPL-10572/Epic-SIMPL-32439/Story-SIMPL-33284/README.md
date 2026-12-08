<!--
key: SIMPL-33284
type: Story
summary: "[API] Governance authority publish a bitstring status list"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-32439]
created: 2026-09-14
updated: 2026-12-01
-->

# SIMPL-33284 - [API] Governance authority publish a bitstring status list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-32439](../README.md) (Epic) › SIMPL-33284 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want to** publish a bitstring status list

**So that** entities (other participants or governance authorities) can verify the current lifecycle state (such as validity or revocation) of a verifiable credential

**Acceptance Criteria**

1. **GIVEN** I am an unauthenticated caller (or any external entity)\
    **AND** I am accessing via the public gateway of the Authority\
    **WHEN** I send a GET /tier1/v2/ssi/statusLists/{statusListId}\
    **THEN** the API returns an HTTP 200 OK status\
    **AND** the response body contains the Bitstring Status List exposed by the Governance Authority in the form of a Verifiable Credential as defined in the standard: \[https://www.w3.org/TR/vc-bitstring-status-list/\]\
    **AND** the response includes the Cache-Control header with value set as the credentialSubject.ttl as specified in the standard
2. **GIVEN** I am an unauthenticated caller (or any external entity)\
    **AND** I am accessing via the public gateway of the Authority\
    **WHEN** I send a GET /tier1/v2/ssi/statusLists/{statusListId} request \
    **AND** the specified status list ID does not exist\
    **THEN** I receive a 404 Not Found response

(1) Update the Tier 1 Gateway configuration to place this endpoint under the public URLs

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32439 - Dataspace Governance Authority - Actions on participant's credentials (Extension)](../README.md) (Epic)

