<!--
key: SIMPL-14459
type: Story
summary: "[API] Participant agent communicates its Tier 1 public key to the Dataspace Governance Authority"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2257]
created: 2025-06-19
updated: 2026-12-01
-->

# SIMPL-14459 - [API] Participant agent communicates its Tier 1 public key to the Dataspace Governance Authority

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-14459 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

participant agent inquiring the Dataspace Governance Authority without any specific Identity Attributes

**I want to**

via an API, communicate to the Dataspace Governance Authority my Tier 1 public key

**So that**

The Dataspace Governance Authority will include it in the next ephemeral proof issuance

**Acceptance Criteria:**

1. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **AND** the request body contains a valid Tier 1 public key (PEM-encoded format)\
    **WHEN** I send a PUT /tierOnePublicKey request\
    **THEN** the API stores the Tier 1 public key\
    **AND** returns HTTP 204 No Content
2. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **AND** the request body does not contain a valid PEM-encoded public key\
    **WHEN** I send a PUT /tierOnePublicKey request\
    **THEN** the API returns HTTP 400 Bad Request\
    **AND** the error detail field contains the message "Invalid public key"
3. **GIVEN** I am a participant agent\
    **AND** I do not provide the credential identifier registered as the one in use by me\
    **WHEN** I send a PUT /tierOnePublicKey request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

