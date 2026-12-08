<!--
key: SIMPL-30088
type: Story
summary: "[API] Update the trusted issuer configuration for accepted VCs"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-13
updated: 2026-12-01
-->

# SIMPL-30088 - [API] Update the trusted issuer configuration for accepted VCs

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30088 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open end user with the Tier 1 user management role (T1UAR_M)

**I want to**

via API, be able to update an existing trusted issuer configuration and define its credential query

**So that**

the authentication service (Keycloak + SSI verifier service) can use the correct configuration over time to validate and accept verifiable credentials from this issuer during authentication

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the request body contains a valid partial update schema payload containing all valid mandatory fields (name, issuerUri, credentialQuery)\
    **AND** the credential verifier service successfully validates the credentialQuery \
    **THEN** I receive a 200 OK response\
    **AND** the configuration modifications are persisted\
    **AND** the response body contains the updated trusted issuer response object
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the target trustedIssuerId does not exist in the system\
    **THEN** I receive a 404 Not Found response
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the request body contains invalid input data formats\
    **AND** the credential verifier service fails to validate the credentialQuery \
    **THEN** I receive a 400 Bad Request response
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the path parameter trustedIssuerId is not in a valid UUID format\
    **THEN** I receive a 400 Bad Request response
5. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke PATCH /tier1/v2/trustedIssuers/{trustedIssuerId} \
    **AND** the credential verifier service returns an invalid response\
    **THEN** I receive a 502 Bad Gateway response
6. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the credential verifier service does not respond in time\
    **THEN** I receive a 504 Gateway Timeout response
7. **GIVEN** I am an unauthenticated user\
    **WHEN** I invoke a PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **THEN** I receive a 401 Unauthorized response
8. **GIVEN** I am an authenticated user without T1UAR_M role\
    **WHEN** I send a PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **THEN** I receive a 403 Forbidden response
9. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is disabled in the deployment configurations of the users-roles backend component\
    **WHEN** I send a PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **THEN** I receive a 403 Forbidden response with the message "Authentication with Verifiable Credential feature disabled"

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

