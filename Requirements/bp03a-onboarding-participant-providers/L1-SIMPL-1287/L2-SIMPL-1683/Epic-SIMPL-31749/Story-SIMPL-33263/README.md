<!--
key: SIMPL-33263
type: Story
summary: "[API] Governance Authority exposes ParticipantCredential schema"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31749]
created: 2026-09-14
updated: 2026-12-01
-->

# SIMPL-33263 - [API] Governance Authority exposes ParticipantCredential schema

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1683](../../README.md) (L2) › [SIMPL-31749](../README.md) (Epic) › SIMPL-33263 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want to** expose an endpoint to publish the schema of a ParticipantCredential

**So that** other participants or entities can formally verify the structure of a ParticipantCredential during the verification process

**Acceptance Criteria**

1. **GIVEN** I am an unauthenticated caller (or any external entity)\
    **AND** I am accessing via the public gateway of the Authority\
    **WHEN** I send a GET /tier1/v2/ssi/schemas/v1/participantCredential\
    **THEN** the API returns an HTTP 200 OK status\
    **AND** the response body contains the JSON schema of the ParticipantCredential exposed by the Governance Authority (1)\
    (1) The ParticipantCredential schema must be served as a static JSON file loaded dynamically as a configuration property of authentication-provider-be\
    (2) Update the Tier 1 Gateway configuration to place this endpoint under the public URLs

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31749 - Governance Authority issues credentials to approved data space participant (Extension)](../README.md) (Epic)

