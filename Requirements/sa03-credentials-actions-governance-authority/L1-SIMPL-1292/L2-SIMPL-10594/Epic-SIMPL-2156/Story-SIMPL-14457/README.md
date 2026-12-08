<!--
key: SIMPL-14457
type: Story
summary: "[API] Participant agent communicates a new certificate signing request (CSR) to Dataspace Governance Authority"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-06-19
updated: 2026-12-01
-->

# SIMPL-14457 - [API] Participant agent communicates a new certificate signing request (CSR) to Dataspace Governance Authority

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-14457 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

participant agent inquiring the Dataspace Governance Authority without any specific Identity Attributes

**I want to**

via an API, communicate to the Dataspace Governance Authority a new certificate signing request (CSR) for my participant identity

**So that**

the Dataspace Governance Authority can use it to issue new credentials to continue securely identifying my participant in the dataspace

**Acceptance Criteria:**

1. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **AND** the request body contains a well-formed CSR (PEM-encoded)\
    **WHEN** I send a PUT /csr request\
    **THEN** the API stores the CSR\
    **AND** returns HTTP 201 Created\
    **AND** the response contains the certificate signing request content (string, PEM format) and the subject information contained in the CSR (commonName, organization, organizationalUnit, country - all strings)
2. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **AND** the request body does not contain a valid PEM-encoded CSR\
    **WHEN** I send a PUT /csr request\
    **THEN** the API returns HTTP 400 Bad Request\
    **AND** the detail field contains the text "Invalid CSR"
3. **GIVEN** I am a participant agent\
    **AND** I do not provide any credentials to identify my agent\
    **WHEN** I send a PUT /csr request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

