<!--
key: SIMPL-30091
type: Story
summary: "[API] Delete a trusted issuer configuration for accepted VCs"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-13
updated: 2026-12-01
-->

# SIMPL-30091 - [API] Delete a trusted issuer configuration for accepted VCs

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30091 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open end user with the Tier 1 user management role (T1UAR_M)

**I want to**

via API, be able to delete an existing trusted issuer and credential query configuration

**So that**

verifiable credentials issued by this VC Issuer are no longer recognised or accepted by the agent for end user authentication

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke DELETE /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the target trustedIssuerId does exist in the system\
    **AND** the status is 'DISABLED'\
    **THEN** I receive a 204 No Content response\
    **AND** the trusted issuer configuration structure is deleted
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke DELETE /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the target trustedIssuerId does exist in the system\
    **AND** the status is 'ENABLED'\
    **THEN** I receive a 409 Conflict response
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke DELETE /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the path parameter trustedIssuerId is not in a valid UUID format\
    **THEN** I receive a 400 Bad Request response
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke DELETE /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the target trustedIssuerId does exist in the system\
    **AND** the request body is malformed\
    **THEN** I receive a 400 Bad Request response
5. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke DELETE /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **AND** the target trustedIssuerId does not exist in the system\
    **THEN** I receive a 404 Not Found response
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I invoke a DELETE /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **THEN** I receive a 401 Unauthorized response
7. **GIVEN** I am an authenticated user without T1UAR_M role\
    **WHEN** I send a DELETE /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **THEN** I receive a 403 Forbidden response
8. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is disabled in the deployment configurations of the users-roles backend component\
    **WHEN** I send a DELETE /tier1/v2/trustedIssuers/{trustedIssuerId}\
    **THEN** I receive a 403 Forbidden response with the message "Authentication with Verifiable Credential feature disabled"

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

