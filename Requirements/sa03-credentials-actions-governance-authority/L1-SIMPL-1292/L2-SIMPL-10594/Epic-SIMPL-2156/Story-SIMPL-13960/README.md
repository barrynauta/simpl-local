<!--
key: SIMPL-13960
type: Story
summary: "[API] Dataspace participant submits CSR to the Dataspace Governance Authority"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-06-05
updated: 2026-12-01
-->

# SIMPL-13960 - [API] Dataspace participant submits CSR to the Dataspace Governance Authority

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-13960 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of a participant with the Tier 2 setup administration role (ONBOARDER_M)

**I want to**

submit the Certificate Signing Request (CSR) associated with a specific key pair to the Dataspace Governance Authority

**So that**

I can obtain new credentials from the Governance Authority (bound to the keypair referenced by the CSR) for participating in the data space

**Acceptance Criteria**:

1. **GIVEN** that I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send a POST /keypairs/{keyPairId}/csr/submit request with a valid keyPairId in the path\
    **THEN** the API forwards the CSR to the Dataspace Governance Authority\
    **AND** responds with 204 No Content to acknowledge successful submission
2. **GIVEN** that I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send a POST /keypairs/{keyPairId}/csr/submit request with an invalid keyPairId in the path\
    **THEN** the API responds with 400 Bad Request
3. **GIVEN** that I am an authenticated user without the ONBOARDER_M role\
    **WHEN** I attempt to submit a CSR\
    **THEN** the API responds with 403 Forbidden
4. **GIVEN** that I am not authenticated\
    **WHEN** I attempt to submit a CSR\
    **THEN** the API responds with 401 Unauthorized
5. **GIVEN** that I provide a non-existing keyPairId\
    **WHEN** I send the submission request\
    **THEN** the API responds with 404 Not Found

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

