<!--
key: SIMPL-12867
type: Story
summary: "[API][IMPROVEMENT] Dataspace participant managing multiple keypairs"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2236]
created: 2025-05-02
updated: 2026-12-01
-->

# SIMPL-12867 - [API][IMPROVEMENT] Dataspace participant managing multiple keypairs

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2236](../README.md) (Epic) › SIMPL-12867 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This API deprecates the previous APIs that managed only a single instance of keypair for an agent (SIMPL-5474). The reason behind this deprecation is to enable the coexistence of more than one keypair definition to permit the rotation of credentials (with different keypairs also) without disrupting the communication between the participant updating their credentials and the other participants in the dataspace.*

**As a**

user of a participant agent with the *Tier 2 setup administration (ONBOARDER_M)* role

**I want to**

create, list (with filtering and pagination), and delete named public/private keypairs via the API using unique identifiers

**So that**

I can manage multiple keypairs within the agent, enabling controlled credential rotation and staging without disrupting the currently active keypair

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send a POST /keypairs request with a unique name (max 255 characters)\
    **THEN** a new public/private keypair is securely generated and stored internally\
    **AND** the private key is never exposed\
    **AND** I receive a response with: id (system-assigned UUID), name (the assigned name), publicKey (PEM-encoded), active, whether the keypair is currently in use by installed credentials, creationTimestamp (timestamp of creation)
2. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** a keypair with the same name already exists\
    **WHEN** I send a POST /keypairs request with that name\
    **THEN** I receive a 409 Conflict response
3. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send a GET /keypairs request with optional filters (name, creationTimestampFrom, creationTimestampTo, active, page, pageSize, sort)\
    **THEN** I receive a paginated list of keypairs with: id, name, publicKey, active, creationTimestamp\
    **AND** pagination metadata: page, pageSize, total, and navigation URIs (first, last, prev, next)
4. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** the specified keypair exists\
    **WHEN** I send a GET /keypairs/{keyPairId} request\
    **THEN** I receive its details: id, name, publicKey, active, creationTimestamp
5. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** the specified keypair does not exist\
    **WHEN** I send a GET /keypairs/{keyPairId} request\
    **THEN** I receive a 404 Not Found response
6. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** the specified keypair exists\
    **AND** it is not active (i.e., not bound to installed credentials)\
    **WHEN** I send a DELETE /keypairs/{keyPairId} request\
    **THEN** the keypair is deleted\
    **AND** I receive a 204 No Content response
7. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** the specified keypair exists\
    **AND** it is active (i.e., currently bound to installed credentials)\
    **WHEN** I send a DELETE /keypairs/{keyPairId} request\
    **THEN** I receive a 409 Conflict response
8. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** the specified keypair does not exist\
    **WHEN** I send a DELETE /keypairs/{keyPairId} request\
    **THEN** I receive a 404 Not Found response
9. **GIVEN** I am not authenticated or authenticated without the ONBOARDER_M role\
    **WHEN** I attempt to interact with any keypair management endpoint\
    **THEN** I receive a 401 Unauthorized or 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2236 - Approved applicant participant - create private/public keypair - API](../README.md) (Epic)

