<!--
key: SIMPL-13681
type: Story
summary: "[API] Dataspace Participant agent retrieves the active keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-05-29
updated: 2026-12-01
-->

# SIMPL-13681 - [API] Dataspace Participant agent retrieves the active keypair

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-13681 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

dataspace agent

**I want to**

retrieve the currently active keypair, which corresponds to the one bound to installed credentials

**So that**

I can access the credential that identifies the participant in the dataspace to perform agent to agent communications

**Acceptance Criteria:**

1. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **AND** an active keypair is present in the system\
    **WHEN** it sends a GET /keypairs/active request\
    **THEN** the API returns HTTP 200 with the following in the response:\
        id: Unique identifier of the active keypair\
        name: Human-readable name\
        publicKey: Public key in PEM format\
        privateKey: Private key in PEM format (used internally only)\
        creationTimestamp: Timestamp when the keypair was generated
2. **GIVEN** no keypair is currently marked as active\
    **WHEN** the caller sends a GET /keypairs/active request\
    **THEN** the API returns HTTP 404 Not Found
3. **GIVEN** more than one keypair is marked as active in the system (an inconsistent state)\
    **WHEN** the caller sends a GET /keypairs/active request\
    **THEN** the API returns HTTP 409 Conflict with an error indicating that multiple active keypairs were found, signalling a configuration or data integrity issue

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

