<!--
key: SIMPL-17646
type: Story
summary: "[API] Participant user retrieves the active credential"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-09-02
updated: 2026-12-01
-->

# SIMPL-17646 - [API] Participant user retrieves the active credential

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-17646 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story outlines the adaptation and migration of the v1 API implementation to v2, based on guidelines derived from the API definition tasks. Linked to this, there are the API definition tasks that explain what this API will substitute.*

**As a**

dataspace agent

**I want to**

retrieve my agent's currently active credential (X.509 certificate in PEM format)

**So that**

I can use the valid credential to authenticate in dataspace interactions and verify my agent identity

**Acceptance Criteria:**

1. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **AND** an active credential is present for my agent\
    **WHEN** I send a GET /tier1/v2/credentials/active request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response body is a JSON object containing at least:\
    content: the credential in PEM format\
    credentialId: the SHA-384 public key hash bound to the credential\
    issuanceDate: timestamp when the credential was issued\
    expiryDate: timestamp when the credential expires
2. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **AND** no credential is currently marked as active for my agent\
    **WHEN** I send a GET /tier1/v2/credentials/active request\
    **THEN** the API returns HTTP 404 Not Found

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

