<!--
key: SIMPL-28595
type: Story
summary: "[API] Data provider retrieve the details of a consent assertion"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27205]
created: 2026-06-05
updated: 2026-12-01
-->

# SIMPL-28595 - [API] Data provider retrieve the details of a consent assertion

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-27082](../../../README.md) (L1) › [SIMPL-27156](../../README.md) (L2) › [SIMPL-27205](../README.md) (Epic) › SIMPL-28595 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open End User responsible with the Consent Manager (CONSENT_M) role, responsible for managing consent assertions

**I want to**

via API, view the details of a consent assertion

**so that**

I can have a complete overview of the assertion, including parties involved and its status

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **AND** a consent assertion has been created in the past\
    **WHEN** I GET /tier1/v1/consentAssertions/{consentAssertionId} on that assertion\
    **THEN** I receive a 200 Ok response\
    **AND** the body of the response contains\
      the assertion ID (UUID) \
      the assertion name (String)\
      the assertion description (String)\
      the assertion type (String)\
      the assertion status (String)\
      the list of key-value metadata pairs (list of string keypairs)\
      the list of parties, with each containing \
         the id of the party (UUID)\
         the participantId (UUID)\
         the participant type (string, PROVIDER or CONSUMER)\
         the notificationRequired boolean flag\
         the acknowledgementRequired boolean flag\
         the acknowledgementStatus (NOT_REQUIRED, ACTIVE, WITHDRAWN)\
     the creation timestamp\
     the update timestamp
2. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the GET /tier1/v1/consentAssertions/{consentAssertionId} API\
    **AND** the consentAssertionId does not map to an existing assertion\
    **THEN** I obtain a 404 Not Found
3. **GIVEN** I am an unauthenticated user\
    **WHEN** I invoke a GET /tier1/v1/consentAssertions/{consentAssertionId}\
    **THEN** I receive a 401 Unauthorized response
4. **GIVEN** I am an authenticated user without CONSENT_M role\
    **WHEN** I send a GET /tier1/v1/consentAssertions/{consentAssertionId}\
    **THEN** I receive a 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27205 - Data Provider consults and updates consent assertions](../README.md) (Epic)

