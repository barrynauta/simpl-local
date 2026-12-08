<!--
key: SIMPL-30094
type: Story
summary: "[API] View the details of a trusted issuer configuration for accepted VCs"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-13
updated: 2026-12-01
-->

# SIMPL-30094 - [API] View the details of a trusted issuer configuration for accepted VCs

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30094 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open end user with the Tier 1 user management role (T1UAR_M)

**I want to**

via API, be able to retrieve a specific trusted issuer configuration by its unique identifier

**So that**

I can inspect its VC verification rules (configured credential query) used for end user authentication and configuration details

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke GET /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the specified trustedIssuerId exists as a valid UUID in the system\
    **THEN** I receive a 200 OK response\
    **AND** the response body contains the stored trusted issuer response object mapping to that ID
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke GET /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the specified trustedIssuerId does not exist in the system\
    **THEN** I receive a 404 Not Found response
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke GET /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the path parameter trustedIssuerId is not in a valid UUID format\
    **THEN** I receive a 400 Bad Request response
4. **GIVEN** I am an unauthenticated user\
    **WHEN** I invoke a GET /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **THEN** I receive a 401 Unauthorized response
5. **GIVEN** I am an authenticated user without T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **THEN** I receive a 403 Forbidden response
6. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is disabled in the deployment configurations of the users-roles backend component\
    **WHEN** I send a GET /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **THEN** I receive a 403 Forbidden response with the message "Authentication with Verifiable Credential feature disabled"

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

