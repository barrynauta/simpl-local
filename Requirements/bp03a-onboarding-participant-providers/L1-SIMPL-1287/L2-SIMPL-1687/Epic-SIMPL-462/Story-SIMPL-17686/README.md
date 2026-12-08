<!--
key: SIMPL-17686
type: Story
summary: "[API] Dataspace participant agent retrieves its information and identity attributes"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-462]
created: 2025-09-02
updated: 2026-12-01
-->

# SIMPL-17686 - [API] Dataspace participant agent retrieves its information and identity attributes

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1687](../../README.md) (L2) › [SIMPL-462](../README.md) (Epic) › SIMPL-17686 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

dataspace agent

**I want to**

retrieve my participant information with my assigned identity attributes from the Dataspace Governance Authority

**So that**

I review the information stored in the Dataspace Governance Authority

**Acceptance Criteria:**

1. **GIVEN** the caller is a participant agent authenticated over mTLS and presents a valid ephemeral proof\
    **WHEN** it sends a GET /echo request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response body is a JSON object containing at least:\
    *id:* the participant UUID\
    *organization:* the participant's organisation name\
    *creationTimestamp:* timestamp when the participant record was created\
    *updateTimestamp:* timestamp of the last update\
    *credentialId:* the current Tier-2 credential identifier\
    *expiryDate:* timestamp when the current credential expires\
    *identityAttributes:* an array of identity attribute objects
2. **GIVEN** the caller is a participant agent authenticated over mTLS\
    **AND** the caller does not provide a Tier-2 credential to identify itself\
    **WHEN** it sends a GET /echo request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-462 - Tier2 credential status page](../README.md) (Epic)

