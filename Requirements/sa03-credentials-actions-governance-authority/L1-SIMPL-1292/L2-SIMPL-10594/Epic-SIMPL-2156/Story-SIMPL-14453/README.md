<!--
key: SIMPL-14453
type: Story
summary: "[API] Participant agent triggers a credential renewal process"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-06-19
updated: 2026-12-01
-->

# SIMPL-14453 - [API] Participant agent triggers a credential renewal process

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-14453 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

participant agent inquiring the Dataspace Governance Authority without any specific Identity Attributes

**I want to**

via an API, request the issuance of a new credential

**So that**

I can ask the Dataspace Governance Authority to renew my identity in the dataspace

**Acceptance Criteria:**

1. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **AND** in the request is present the PEM format of a CSR\
    **WHEN** I send a POST /credentials/renew request\
    **THEN** the API returns HTTP 204 No Content\
    **AND** the renewal request is stored in the Dataspace Governance Authority agent
2. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **AND** in the request is present an invalid CSR\
    **WHEN** I send a POST /credentials/renew request\
    **THEN** the API returns HTTP 400 Bad Request and the error detail is "Invalid CSR"
3. **GIVEN** I am a participant agent\
    **AND** I do not provide any credentials to identify my agent\
    **WHEN** I send a POST /credentials/renew request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

