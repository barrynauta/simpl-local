<!--
key: SIMPL-12357
type: Story
summary: "[API] Dataspace Participant agent requests its credentials"
status: Ready for DG Acceptance
priority: Medium
impact_on: Business
to_integrate: "Yes"
parents: [SIMPL-2156]
created: 2025-04-16
updated: 2026-12-01
-->

# SIMPL-12357 - [API] Dataspace Participant agent requests its credentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-12357 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace participant agent

**I want to**

get my issued credentials from the Dataspace Governance Authority

**So that**

I can choose and download one of the credentials

**Acceptance Criteria**

1. **GIVEN** that I am a dataspace participant agent with an installed active credentials **WHEN** I send a request to the Dataspace Governance Authority to retrieve my issued credentials **THEN** the API should return a list of all credentials associated with the agent.
2. **GIVEN** that I am a dataspace participant agent with installed active credentials **WHEN** I have multiple credentials issued **THEN** the list returned contains these fields:
    1. Status (e.g., Valid, Revoked, Suspended, Expired)
    2. Issuance date
    3. Expiration date
    4. CredentialId (sha384 of the public key bound to credential)
    5. Content (PEM formatted certificate)
3. **GIVEN** that I am a dataspace participant agent **AND** the installed credentials are expired/revoked/suspended **WHEN** I send a request to the Dataspace Governance Authority to retrieve my issued credentials **THEN** the API should return a 401 Unauthorized error.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

