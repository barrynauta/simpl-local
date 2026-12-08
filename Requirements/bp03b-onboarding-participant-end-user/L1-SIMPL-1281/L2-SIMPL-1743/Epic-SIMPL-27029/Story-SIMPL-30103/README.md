<!--
key: SIMPL-30103
type: Story
summary: "[API] View the list of a trusted issuer configurations for accepted VCs"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-13
updated: 2026-12-01
-->

# SIMPL-30103 - [API] View the list of a trusted issuer configurations for accepted VCs

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30103 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open end user with the Tier 1 user management role (T1UAR_M)

**I want to**

via API,  search and list stored trusted issuer configurations and optionally use filters

**So that**

I can inspect a paginated overview of all trusted issuer configurations currently registered in the platform

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I send a GET /tier1/v2/trustedIssuers\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of Trusted Issuers
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I send a GET /tier1/v2/trustedIssuers\
    **AND** I specified a search filter (name issuerUri status) (1)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of Trusted Issuers that match the filter criteria
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I send a GET /tier1/v2/trustedIssuers\
    **AND** I specified a search filter (name issuerUri status) (1)\
    **AND** the filter does not match any registered Trusted Issuer\
    **THEN** I receive a 200 OK response\
    **AND** I receive an empty paginated list
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I send a GET /tier1/v2/trustedIssuers\
    **AND** I specified a sort parameter (creationTimestamp updateTimestamp issuerName issuerUri status)\
    **THEN**  I receive a 200 OK response \
    **AND** I receive a paginated list of Trusted Issuers sorted according to the specified criterion
5. **GIVEN** I am an authenticated user withT1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I send a GET /tier1/v2/trustedIssuers\
    **AND** the request is malformed\
    **THEN** I receive a 400 Bad Request response
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /tier1/v2/trustedIssuers\
    **THEN** I receive a 401 Unauthorized response
7. **GIVEN** I am an authenticated user without T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/trustedIssuers\
    **THEN** I receive a 403 Forbidden response
8. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is disabled in the deployment configurations of the users-roles backend component\
    **WHEN** I send a GET /tier1/v2/trustedIssuers\
    **THEN** I receive a 403 Forbidden response with the message "Authentication with Verifiable Credential feature disabled"

(1) Multiple search filters can be applied simultaneously, and string searches support partial matches and case-insensitive matching.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

