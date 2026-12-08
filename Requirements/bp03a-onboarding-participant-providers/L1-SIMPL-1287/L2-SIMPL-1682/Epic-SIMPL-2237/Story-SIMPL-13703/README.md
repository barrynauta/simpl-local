<!--
key: SIMPL-13703
type: Story
summary: "[API][IMPROVEMENT] Dataspace participant imports a public/private keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2237]
created: 2025-05-29
updated: 2026-12-01
-->

# SIMPL-13703 - [API][IMPROVEMENT] Dataspace participant imports a public/private keypair

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2237](../README.md) (Epic) › SIMPL-13703 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This API deprecates the previous APIs that managed only a single instance of keypair for an agent (SIMPL-5475). The reason behind this deprecation is to enable the coexistence of more than one keypair definition to permit the rotation of credentials (with different keypairs also) without disrupting the communication between the participant updating their credentials and the other participants in the dataspace.*

**As A**

user of a participant agent with the Tier 2 setup administration (ONBOARDER_M) role

**I want to**

import a public/private keypair into the participant agent

**So that**

I can use externally generated cryptographic material to set up secure credentials and enable trusted agent communication in the dataspace

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** the name is not associated with an existing keypair\
    **WHEN** I send a POST /keypairs/import request with a name, a valid publicKey, and privateKey in PEM format\
    **THEN** the API responds with 201 Created\
    **AND** the response body includes: id (system-assigned UUID), name (the provided name), publicKey (PEM-encoded), creationTimestamp (timestamp of import), active set to false\
    **AND** the keypair is successfully stored in the participant agent
2. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** the name is already associated with an existing keypair\
    **WHEN** I send a POST /keypairs/import request\
    **THEN** the API responds with 409 Conflict\
    **AND** the keypair is not imported
3. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** the provided keypair uses an algorithm that is not allowed by the agent's current deployment configuration\
    **WHEN** I send a POST /keypairs/import request\
    **THEN** the API responds with 409 Conflict\
    **AND** the keypair is not imported
4. **GIVEN** I am not authenticated\
    **WHEN** I send a POST /keypairs/import request\
    **THEN** the API responds with 401 Unauthorized
5. **GIVEN** I am authenticated\
    **AND** I do not have the ONBOARDER_M role\
    **WHEN** I send a POST /keypairs/import request\
    **THEN** the API responds with 403 Forbidden

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2237 - Approved applicant participant - store already created private/public keypair - API](../README.md) (Epic)

