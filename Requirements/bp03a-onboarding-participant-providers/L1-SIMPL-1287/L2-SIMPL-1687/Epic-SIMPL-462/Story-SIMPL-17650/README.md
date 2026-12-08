<!--
key: SIMPL-17650
type: Story
summary: "[API] Participant user retrieves dataspace echo diagnostics"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
components: [IAA]
parents: [SIMPL-462]
created: 2025-09-02
updated: 2026-12-01
-->

# SIMPL-17650 - [API] Participant user retrieves dataspace echo diagnostics

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1687](../../README.md) (L2) › [SIMPL-462](../README.md) (Epic) › SIMPL-17650 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story outlines the adaptation and migration of the v1 API implementation to v2, based on guidelines derived from the API definition tasks. Linked to this, there are the API definition tasks that explain what this API will substitute.*

**As a**

participant user with no specific roles in the agent

**I want to**

retrieve echo diagnostics from the Dataspace Governance Authority

**So that**

I can verify tier-2 connectivity, mutual TLS status, and see the identity attributes recognised for my user and agent

**Acceptance Criteria:**

1. **GIVEN** that I am an authenticated user with no specific role\
    **WHEN** I send a GET /echo request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response body is a JSON object containing at least:\
    *id:* the participant UUID of my agent\
    *connectionStatus:* the connection status between the agent and the Dataspace Governance Authority\
    *mtlsStatus:* whether mutual TLS is established\
    *userIdentityAttributes:* the list of identity attributes assigned to me\
    *identityAttributes:* the list of dataspace identity attributes\
    *organization:* my agent's organization name\
    *credentialId:* the public key hash bound to the active credential\
    *expiryDate:* the active credential expiry timestamp\
    *username* and *email:* my account identifiers
2. **GIVEN** that I am not authenticated\
    **WHEN** I send a GET /echo request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-462 - Tier2 credential status page](../README.md) (Epic)

