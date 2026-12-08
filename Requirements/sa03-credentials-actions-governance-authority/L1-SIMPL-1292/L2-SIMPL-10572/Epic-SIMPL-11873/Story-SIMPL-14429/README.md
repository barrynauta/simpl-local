<!--
key: SIMPL-14429
type: Story
summary: "[API] Dataspace Governance Authority retrieves the credentials of a participant"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-18
updated: 2026-12-01
-->

# SIMPL-14429 - [API] Dataspace Governance Authority retrieves the credentials of a participant

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14429 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with either Tier 2 identity attributes manager (IATTR_M), or Tier 2 authorization operator (NOTARY)

**I want to**

via an API, retrieve the list of credentials associated with a participant

**So that**

I can inspect issued credentials

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the participant with the specified participantId exists\
    **AND** one or more credentials are available for that participant\
    **WHEN** I send a GET /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response contains an array of credentials, each with the following fields:\
    status (enumeration, possible values are VALID, EXPIRED, REVOKED, SUSPENDED) - the status of the credential\
    lastStatusChangeDate (timestamp) - timestamp of the last change of status for the credential\
    issuanceDate (timestamp) - timestamp when the credential is issued\
    expiryDate (timestamp) - Timestamp when the credential is expiring\
    credentialId (string) - public key hash (sha384) bound to the credential\
    content (PEM format) - the credential (x.509 certificate)\
    participant (object) - the participant's information\
    **AND** the response contains participant information related to credentials issuance and request issuance:\
    renew (object) - the participant's information regarding their latest rewnal request and when the request was submitted\
    installedCRS (object - optional) - the participant's CSR information\
    **AND** includes pagination metadata:\
    page (integer) - current page number\
    pageSize (integer) - number of items per page\
    total (integer) - total number of credentials\
    first, last, prev, next and self (URIs) - navigation links
2. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **WHEN** I send a GET /participants/{participantId}/credentials request\
    **AND** I specified a search filter\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of credentials that match the filter criteria
3. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **WHEN** I send a GET /participants/ {participantId}/credentials request\
    **AND** I specified a search filter\
    **AND** the filter does not match any participant\
    **THEN** I receive a 200 OK response\
    **AND** I receive an empty paginated list
4. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **WHEN** I call GET /participants\
    **AND** I specified issuanceDate descending/ascending as sorting parameter\
    **THEN** I receive a paginated list of participants sorted by issuanceDate descending/ascending
5. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the specified participantId is not in a valid UUID format\
    **WHEN** I send a GET /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 400 Bad Request
6. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the participant with the specified participantId does not exist\
    **WHEN** I send a GET /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 404 Not Found
7. **GIVEN** I am an authenticated user without the NOTARY or IATTR_M roles\
    **WHEN** I send a GET /participants/{participantId}/credentials request\
    **THEN** the API returns HTTP 403 Forbidden
8. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /participants/ {participantId}/credentials request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

