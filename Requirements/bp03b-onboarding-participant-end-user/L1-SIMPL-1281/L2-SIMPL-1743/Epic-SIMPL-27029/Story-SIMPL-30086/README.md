<!--
key: SIMPL-30086
type: Story
summary: "[API] Store the trusted issuer configuration for accepted VCs"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-13
updated: 2026-12-01
-->

# SIMPL-30086 - [API] Store the trusted issuer configuration for accepted VCs

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30086 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open end user with the Tier 1 user management role (T1UAR_M)

**I want to**

via API, be able to store a new trusted issuer configuration and define its credential query

**So that**

the authentication service (Keycloak + SSI verifier service) can use this configuration to validate and accept verifiable credentials from this issuer during authentication

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke POST /tier1/v2/trustedIssuers\
    **AND** the request body contains all valid mandatory fields (name, issuerUri, credentialQuery - name and issuerUri are unique)\
    **AND** the credential verifier service successfully validates the credentialQuery \
    **THEN** I receive a 201 Created response\
    **AND** the trusted issuer configuration is stored in the system with status ENABLED\
    **AND** the response body contains the details of the created Trusted Issuer response object
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke POST /tier1/v2/trustedIssuers\
    **AND** the request body contains a credentialQuery that is not a valid JSON object\
    **THEN** I receive a 400 Bad Request response
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke POST /tier1/v2/trustedIssuers\
    **AND** the request body contains a credentialQuery that is not a valid JSON object\
    **AND** the credential verifier service (1) fails to validate the credentialQuery \
    **THEN** I receive a 400 Bad Request response
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke POST /tier1/v2/trustedIssuers\
    **AND** the request body includes an issuerUri that already exists in the system\
    **THEN** I receive a 409 Conflict response
5. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke POST /tier1/v2/trustedIssuers\
    **AND** the credential verifier service returns an invalid response (anything other than the expected 201 or 400)\
    **THEN** I receive a 502 Bad Gateway response
6. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke POST /tier1/v2/trustedIssuers\
    **AND** the credential verifier service does not respond\
    **THEN** I receive a 504 Gateway Timeout response
7. **GIVEN** I am an unauthenticated user\
    **WHEN** I invoke a POST /tier1/v2/trustedIssuers\
    **THEN** I receive a 401 Unauthorized response
8. **GIVEN** I am an authenticated user without T1UAR_M role\
    **WHEN** I send a POST /tier1/v2/trustedIssuers\
    **THEN** I receive a 403 Forbidden response
9. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is disabled in the deployment configurations of the users-roles backend component\
    **WHEN** I send a POST /tier1/v2/trustedIssuers\
    **THEN** I receive a 403 Forbidden response with the message "Authentication with Verifiable Credential feature disabled"

(1) Verifier Service url is loaded from user-roles microservice configuration

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

