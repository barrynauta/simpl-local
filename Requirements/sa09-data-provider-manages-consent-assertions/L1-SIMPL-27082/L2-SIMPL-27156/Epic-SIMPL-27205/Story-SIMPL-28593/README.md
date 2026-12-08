<!--
key: SIMPL-28593
type: Story
summary: "[API] Data provider updates consent assertion"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27205]
created: 2026-06-05
updated: 2026-12-01
-->

# SIMPL-28593 - [API] Data provider updates consent assertion

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-27082](../../../README.md) (L1) › [SIMPL-27156](../../README.md) (L2) › [SIMPL-27205](../README.md) (Epic) › SIMPL-28593 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open End User responsible with the Consent Manager (CONSENT_M) role, responsible for managing consent assertions

**I want to**

via API, update the details of a consent assertion including name, description and metadata

**So that**

I can correct or enrich the assertion's information without having to recreate it.

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId} API\
    **AND** the body contains \
     the name (mandatory, min length 3, max length 255)\
     the description (mandatory, min length 3, max length 2048)\
     a list of key-value metadata (key min length 1, key max length 22, value min length 1, value max length 2048)\
    **THEN** I obtain a 200 OK response\
    **AND** the body contains the details of the assertion
2. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId} API\
    **AND** the name or descriptions do not comply with the required presence or field length\
    **THEN** I obtain a 400 Bad Request
3. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId} API\
    **AND** the key-value metadata list contains duplicated keys\
    **THEN** I obtain a 400 Bad Request
4. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId} API\
    **AND** the consentAssertionId does not map to an existing assertion\
    **THEN** I obtain a 404 Not Found
5. **GIVEN** I am an unauthenticated user\
    **WHEN** I invoke a PATCH /tier1/v1/consentAssertions/{consentAssertionId}\
    **THEN** I receive a 401 Unauthorized response
6. **GIVEN** I am an authenticated user without CONSENT_M role\
    **WHEN** I send a PATCH /tier1/v1/consentAssertions/{consentAssertionId}\
    **THEN** I receive a 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27205 - Data Provider consults and updates consent assertions](../README.md) (Epic)

