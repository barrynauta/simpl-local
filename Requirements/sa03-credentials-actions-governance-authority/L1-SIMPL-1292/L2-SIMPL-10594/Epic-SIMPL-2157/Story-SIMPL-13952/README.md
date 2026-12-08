<!--
key: SIMPL-13952
type: Story
summary: "[API] Dataspace participant retrieves current keypair encryption algorithm"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-06-04
updated: 2026-12-01
-->

# SIMPL-13952 - [API] Dataspace participant retrieves current keypair encryption algorithm

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-13952 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of a participant with the Tier 2 setup administration role (ONBOARDER_M)

**I want to**

retrieve information about the encryption algorithm currently configured for keypairs in the agent

**So that**

I can ensure that any imported keypairs match the encryption configuration expected by the agent

**Acceptance Criteria**:

1. **GIVEN** that I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send a GET /keypairs/algorithm request\
    **THEN** the API responds with a JSON response containing the configured agent encryption algorithm details, including the signature algorithm, cryptographic algorithm, cryptographic algorithm name for reading keypairs, and key length  in place for the keypairs
2. **GIVEN** that I am an authenticated user without the ONBOARDER_M role\
    **WHEN** I attempt to send a request to retrieve the encryption algorithm\
    **THEN** the API responds with 403 Forbidden
3. **GIVEN** that I am not authenticated\
    **WHEN** I attempt to send a request to retrieve the encryption algorithm\
    **THEN** the API responds with 401 Unauthorized
4. **GIVEN** that the encryption algorithm configuration is not available or not found in the agent\
    **WHEN** I send a GET /keypairs/algorithm request\
    **THEN** the API responds with 404 Not Found

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

