<!--
key: SIMPL-12880
type: Story
summary: "[API][REFACTORING] Participant generating a CSR for a specific keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2239]
created: 2025-05-05
updated: 2026-12-01
-->

# SIMPL-12880 - [API][REFACTORING] Participant generating a CSR for a specific keypair

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2239](../README.md) (Epic) › SIMPL-12880 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story is a refactoring story SIMPL-5482, where the generation of CSR was only for the one keypair stored inside the agent. This API refactoring enable to specify the keypair identifier.*

**As A**

user of a participant agent with the *Tier 2 setup administration (ONBOARDER_M)* role

**I want**

to generate a Certificate Signing Request (CSR) for a specific keypair stored in the agent

**So that**

I can obtain a CSR that can be submitted to a certificate authority for signing a credentials generation request

**Acceptance Criteria:**

- **GIVEN** I am an authenticated user with the ONBOARDER_M role\
  **WHEN** I send a POST /keypairs/{keyPairId}/csr request with a valid keyPairId path parameter (UUID of an existing keypair) and a request body containing all required DN fields: commonName, organization, organizationalUnit, and country\
  **THEN** the API responds with HTTP 200 OK,  and a JSON response containing a PEM-encoded CSR string (under the csr field)
- **GIVEN** the provided keyPairId does not match any keypair stored in the agent\
  **WHEN** I send a POST /keypairs/{keyPairId}/csr request with a valid keyPairId path parameter and a request body containing all required DN fields\
  **THEN** the API responds with HTTP 404 Not Found
- **GIVEN** I am not authenticated\
  **WHEN** I send a POST /keypairs/{keyPairId}/csr request with a valid keyPairId path parameter and a request body containing all required DN fields\
  **THEN** the API responds with HTTP 401 Unauthorized
- **GIVEN** I am authenticated but do not have the ONBOARDER_M role\
  **WHEN** I send a POST /keypairs/{keyPairId}/csr request with a valid keyPairId path parameter and a request body containing all required DN fields\
  **THEN** the API responds with HTTP 403 Forbidden

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2239 - Approved applicant participant - create credentials creation request - API](../README.md) (Epic)

