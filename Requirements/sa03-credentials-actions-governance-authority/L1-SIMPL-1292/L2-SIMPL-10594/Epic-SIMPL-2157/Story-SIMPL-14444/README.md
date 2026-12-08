<!--
key: SIMPL-14444
type: Story
summary: "[API] Participant agent retrieves its own issued credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-06-19
updated: 2026-12-01
-->

# SIMPL-14444 - [API] Participant agent retrieves its own issued credentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-14444 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

participant agent inquiring the Dataspace Governance Authority without any specific Identity Attributes

**I want to**

via an API, retrieve the list of identity credentials that have been issued to me

**So that**

I can inspect and store the credentials that identify my participant in the dataspace

**Acceptance Criteria:**

1. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **WHEN** I send a GET /credentials request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response contains a list of credentials issued to my participant\
    **AND** each credential includes the following fields:\
     status (enumeration: VALID, EXPIRED, REVOKED, SUSPENDED) - current status of the credential\
     lastStatusChangeDate (timestamp) - last time the credential status changed\
     issuanceDate (timestamp) - when the credential was issued\
     expiryDate (timestamp) - when the credential expires\
     credentialId (string) - hash identifier of the credential\
     content (string, PEM format) - the credential in X.509 format\
     participant (object) - participant information linked to the credential\
    **AND** the response contains participant information related to credentials issuance and request issuance:\
    renew (object) - the participant's information regarding their latest renewal request and when the request was submitted\
    installedCRS (object - optional) - the participant's CSR information\
    **AND** the response includes pagination metadata:\
     page, pageSize, total (integers) - pagination info\
     first, last, prev, next, self (URIs) - navigation links
2. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS\
    **AND** I provide search filters by issuanceDate (timestamp interval)\
    **WHEN** I send a GET /credentials request\
    **THEN** the API returns HTTP 200 OK\
    **AND** returns a paginated list of matching credentials
3. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS\
    **AND** I provide an ascending/descending sort parameter by issuanceDate\
    **WHEN** I send a GET /credentials request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the API returns credentials sorted by issuanceDate in ascending or descending order
4. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS\
    **AND** I specified an invalid timestamp as issuanceDate filter\
    **WHEN** I send a GET /credentials request\
    **THEN** the API returns HTTP 400 Bad Request
5. **GIVEN** I am a participant agent\
    **AND** I do not provide the credential identifier registered as the one in use by me\
    **WHEN** I send a GET /credentials request\
    **THEN** it returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

