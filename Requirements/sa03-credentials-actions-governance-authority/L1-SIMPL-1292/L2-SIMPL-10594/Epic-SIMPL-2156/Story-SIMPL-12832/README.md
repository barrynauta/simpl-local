<!--
key: SIMPL-12832
type: Story
summary: "[API] Dataspace participant requests new credential issuance"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-04-30
updated: 2026-12-01
-->

# SIMPL-12832 - [API] Dataspace participant requests new credential issuance

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-12832 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of a participant with the *Tier 2 setup administration role* (ONBOARDER_M) role

**I want to**

request for the issuance of new credentials to the Dataspace Governance Authority

**So that**

the Dataspace Governance Authority is informed that I, as a participant, am requesting a credential renewal

**Acceptance Criteria:**

1. **GIVEN** that I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send a POST /keypairs/{keyPairId}/renew request with a keyPairId in the path (UUID format) and a request body containing the required fields: commonName, country, organization, and organizationalUnit\
    **THEN** the API forwards the credential renewal request to the Dataspace Governance Authority\
    **AND** responds with 204 No Content to acknowledge successful submission
2. **GIVEN** that I am an authenticated user without the ONBOARDER_M role\
    **WHEN** I attempt to send a credential renewal request\
    **THEN** the API responds with 403 Forbidden
3. **GIVEN** that I am not authenticated\
    **WHEN** I attempt to send a credential renewal request\
    **THEN** the API responds with 401 Unauthorized
4. **GIVEN** that I provide an invalid or non-existing keyPairId\
    **WHEN** I send a credential renewal request\
    **THEN** the API responds with 404 Not Found

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

