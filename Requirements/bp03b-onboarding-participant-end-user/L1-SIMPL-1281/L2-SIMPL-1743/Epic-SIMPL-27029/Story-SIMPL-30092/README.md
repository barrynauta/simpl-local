<!--
key: SIMPL-30092
type: Story
summary: "[API] Update the status of a trusted issuer configuration for accepted VCs"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-13
updated: 2026-12-01
-->

# SIMPL-30092 - [API] Update the status of a trusted issuer configuration for accepted VCs

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30092 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open end user with the Tier 1 user management role (T1UAR_M)

**I want to**

via API, be able to update the operational status of an existing trusted issuer configuration

**So that**

I can temporarily enable or disable the VC verification rules (configured credential query) for end user authentication of an issuer without permanently deleting it.

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}/status\
    **AND** the request body contains a valid status and update reason\
    **THEN** I receive a 200 OK response\
    **AND** the new status is applied to the trusted issuer configuration rules\
    **AND** the response body contains the updated trusted issuer configuration object
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}/status\
    **AND** the target trustedIssuerId does not exist in the system\
    **THEN** I receive a 404 Not Found response
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}/status\
    **AND** the request body is malformed\
    **THEN** I receive a 400 Bad Request response
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}/status\
    **AND** the path parameter trustedIssuerId is not in a valid UUID format\
    **THEN** I receive a 400 Bad Request response
5. **GIVEN** I am an unauthenticated user\
    **WHEN** I invoke a PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}/status\
    **THEN** I receive a 401 Unauthorized response
6. **GIVEN** I am an authenticated user without T1UAR_M role\
    **WHEN** I send a PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}/status\
    **THEN** I receive a 403 Forbidden response
7. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is disabled in the deployment configurations of the users-roles backend component\
    **WHEN** I send a PATCH /tier1/v2/trustedIssuers/{trustedIssuerId}/status\
    **THEN** I receive a 403 Forbidden response with the message "Authentication with Verifiable Credential feature disabled"

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

