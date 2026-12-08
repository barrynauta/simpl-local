<!--
key: SIMPL-28594
type: Story
summary: "[API] Data Provider lists and filters consent assertions"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27205]
created: 2026-06-05
updated: 2026-12-01
-->

# SIMPL-28594 - [API] Data Provider lists and filters consent assertions

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-27082](../../../README.md) (L1) › [SIMPL-27156](../../README.md) (L2) › [SIMPL-27205](../README.md) (Epic) › SIMPL-28594 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open End User responsible with the Consent Manager (CONSENT_M) role, responsible for managing consent assertions

**I want to**

via API, view the list of consent assertions created within the system

**so that**

I have a clear overview of the consent assertions created within my agent, which allows me to properly manage the assertions.

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with CONSENT_M role\
    **WHEN** I send a GET /tier1/v1/consentAssertions API request\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of consent assertions with:\
      the assertion ID (UUID) \
      the assertion name (String)\
      the assertion description (String)\
      the assertion type (String)\
      the assertion status (String)\
      the list of key-value metadata pairs (list of string keypairs)\
      the list of parties, with each containing \
         the ID of the party (UUID)\
         the participantId (UUID)\
         the participant type (string, PROVIDER or CONSUMER)\
         the notificationRequired boolean flag\
         the acknowledgementRequired boolean flag\
         the acknowledgementStatus (NOT_REQUIRED, ACTIVE, WITHDRAWN)\
    **AND** pagination metadata: page, pageSize, total, and navigation URIs (first, last, prev, next)
2. **GIVEN** I am an authenticated user with CONSENT_M role\
    **WHEN** I send a GET /tier1/v1/consentAssertions\
    **AND** I specified a search filter (name, status, type, metadata)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of consent assertions that match the filter criteria\*`*`
3. **GIVEN** I am an authenticated user with CONSENT_M role\
    **WHEN** I send a GET /tier1/v1/consentAssertions\
    **AND** I specified one or more sorting criteria (name, status, type, creationTimestamp, updateTimestamp, all in ascending or desending order)\
    **THEN** I receive a paginated list of consent assertions sorted by the given criteria
4. **GIVEN** I am an unauthenticated user\
    **WHEN** I invoke a GET /tier1/v1/consentAssertions\
    **THEN** I receive a 401 Unauthorized response
5. **GIVEN** I am an authenticated user without CONSENT_M role\
    **WHEN** I send a GET /tier1/v1/consentAssertions\
    **THEN** I receive a 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27205 - Data Provider consults and updates consent assertions](../README.md) (Epic)

