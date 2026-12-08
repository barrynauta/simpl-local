<!--
key: SIMPL-28591
type: Story
summary: "[API] Data Provider updates consent assertion status"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-27206]
created: 2026-06-05
updated: 2026-12-01
-->

# SIMPL-28591 - [API] Data Provider updates consent assertion status

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-26083](../../../README.md) (L1) › [SIMPL-27195](../../README.md) (L2) › [SIMPL-27206](../README.md) (Epic) › SIMPL-28591 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Data Provider End User with the Consent Manager role (CONSENT_M)

**I want**

via API, to update the acknowledgement status of my party within a consent assertion

**So that**

the overall assertion status is recalculated to reflect my acknowledgement decision and access control decisions are enforced accordingly

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** my participant is included in the assertion as a party with acknowledgementRequired set to true\
    **AND** the body of the request contains a status valued to ACTIVE\
    **AND** the body of the request contains a reason for the activation\
    **THEN** I obtain a 200 OK response\
    **AND** the body of the response contains the updated assertion details\
    **AND** my party acknowledgementStatus is updated to ACTIVE
2. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** my participant is included in the assertion as a party with acknowledgementRequired set to true\
    **AND** the body of the request contains a status valued to WITHDRAWN\
    **AND** the body of the request contains a reason for the withdrawal\
    **THEN** I obtain a 200 OK response\
    **AND** my party acknowledgementStatus is updated to WITHDRAWN
3. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** my party acknowledgementStatus is successfully updated\
    **AND** all parties with acknowledgementRequired set to true have their status valued to ACTIVE\
    **THEN** the overall assertion status is set to ACTIVE
4. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** my party acknowledgementStatus is successfully updated\
    **AND** at least one party with acknowledgementRequired set to true has their status valued to WITHDRAWN\
    **THEN** the overall assertion status is set to WITHDRAWN
5. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** my participant is included in the assertion as a party with acknowledgementRequired set to false\
    **THEN** I obtain a 403 Forbidden response\
    **AND** the response contains an error mentioning that the calling party is not required to provide an acknowledgement for this assertion
6. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** my participant is not included in the assertion as a party\
    **THEN** I obtain a 403 Forbidden response\
    **AND** the response contains an error mentioning that the calling participant is not a party of this assertion
7. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** the consentAssertionId does not correspond to an existing assertion\
    **THEN** I obtain a 404 Not Found response
8. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** the body of the request contains a status valued to something other than ACTIVE or WITHDRAWN\
    **THEN** I obtain a 400 Bad Request response\
    **AND** the response contains an error mentioning that the only accepted values are ACTIVE and WITHDRAWN
9. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** the body of the request does not contain a status value\
    **THEN** I obtain a 400 Bad Request response\
    **AND** the response contains an error mentioning that the status field is mandatory
10. **GIVEN** I am an unauthenticated user\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **THEN** I receive a 401 Unauthorized response
11. **GIVEN** I am an authenticated user without the CONSENT_M role\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API \
    **THEN** I receive a 403 Forbidden response
12. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** the body contains the WITHDRAWN status\
    **AND** the party status is already WITHDRAWN\
    **THEN** I obtain a 422 Unprocessable Entity error
13. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** the body contains the ACTIVE status\
    **AND** the party status is already ACTIVE\
    **THEN** I obtain a 422 Unprocessable Entity error
14. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId}/status API\
    **AND** the body of the request does not contain a reason for the status change\
    **THEN** I obtain a 400 Bad Request response\
    **AND** the response contains an error mentioning that the reason field is mandatory

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27206 - Data Provider withdraws and reactivates consent assertions](../README.md) (Epic)

