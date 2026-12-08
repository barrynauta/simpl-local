<!--
key: SIMPL-13962
type: Story
summary: "[API] Dataspace participant retrieves credentials associated with a keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-06-05
updated: 2026-12-01
-->

# SIMPL-13962 - [API] Dataspace participant retrieves credentials associated with a keypair

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-13962 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of a participant with the Tier 2 setup administration role (ONBOARDER_M)

**I want to**

retrieve the list of credentials issued for a given keypair

**So that**

I can inspect the credential associated with a specific keypair

**Acceptance Criteria**:

1. **GIVEN** that I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send a GET /keypairs/{keyPairId}/credentials request with a valid keyPairId\
    **THEN** the API responds with 200 OK\
    **AND** the response body contains a paginated list of credential entries associated with the keypair
2. **GIVEN** that I am an authenticated user with the ONBOARDER_M role\
    **AND** I am sending a GET /keypairs/{keyPairId}/credentials request with a valid keyPairId\
    **WHEN** I provide query parameters to sort (ascending or descending) on the issuanceDate\
    **THEN** the API returns the credentials sorted in the specified order
3. **GIVEN** that I am an authenticated user with the ONBOARDER_M role\
    **AND** I am sending a GET /keypairs/{keyPairId}/credentials request with a valid keyPairId\
    **WHEN** I provide query parameters to filter on issuance date interval, or expiry date interval\
    **THEN** the API returns only the credentials matching the given filters
4. **GIVEN** that I am an authenticated user without the ONBOARDER_M role\
    **WHEN** I attempt to retrieve the credentials of a keypair\
    **THEN** the API responds with 403 Forbidden
5. **GIVEN** that I am not authenticated\
    **WHEN** I attempt to retrieve the credentials of a keypair\
    **THEN** the API responds with 401 Unauthorized
6. **GIVEN** that I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send a GET /keypairs/{keyPairId}/credentials request with an invalid or non-existing keyPairId\
    **THEN** the API responds with 404 Not Found
7. **GIVEN** that I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send a GET /keypairs/{keyPairId}/credentials request with unsupported or malformed query parameters\
    **THEN** the API responds with 400 Bad Request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

