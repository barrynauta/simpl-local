<!--
key: SIMPL-14448
type: Story
summary: "[API] Participant agent selects the new credential"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-06-19
updated: 2026-12-01
-->

# SIMPL-14448 - [API] Participant agent selects the new credential

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-14448 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

participant agent inquiring the Dataspace Governance Authority without any specific Identity Attributes

**I want to**

via an API, send my new installed credential's credentialId

**So that**

I can continue participating in the dataspace with an up-to-date and valid credential

**Acceptance Criteria:**

1. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **AND** another credential is currently issued to my participant\
    **WHEN** I send a PATCH /credentials request\
    **AND** I specify in the request the new credential (sha-284 format) I want to use next\
    **THEN** the API returns HTTP 204 No Content\
    **AND** the Dataspace Governance Authority set this credential as the one currently active
2. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **AND** I specify in the request a credentialId that is not the valid (not a sha-384 formatted value)\
    **WHEN** I send a PATCH /credentials request\
    **THEN** returns HTTP 400 Bad Request \
    **AND** the error detail field contains the message "Invalid credential id"
3. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **AND** I specify in the request the new credential\
    **AND** there is no existing credential for my participant\
    **WHEN** I send a PATCH /credentials request\
    **THEN** returns HTTP 400 Bad Request\
    **AND** the error detail field contains the message "Invalid credential id"
4. **GIVEN** I am a participant agent\
    **AND** I do not provide the credential identifier registered as the one in use by me\
    **WHEN** I send a PATCH /credentials request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

