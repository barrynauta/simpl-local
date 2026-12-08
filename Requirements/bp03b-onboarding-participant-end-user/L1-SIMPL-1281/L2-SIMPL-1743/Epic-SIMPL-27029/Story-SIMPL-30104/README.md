<!--
key: SIMPL-30104
type: Story
summary: "[API] View the configured Verifier Service on the Participant Agent"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-07-13
updated: 2026-12-01
-->

# SIMPL-30104 - [API] View the configured Verifier Service on the Participant Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-30104 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open end user with the Tier 1 user management role (T1UAR_M)

**I want to**

via API, be able to view the global configuration of the verifier service and its query language

**So that**

I can determine what verifier service type and credential query languages are currently supported by the platform

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is enabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke GET /tier1/v2/trustedIssuers/verifierServiceConfiguration\
    **THEN** I receive a 200 OK response\
    **AND** the response body returns the active verifier service type the accepted credential query language, a link (absolute URL) to the documentation and a boolean value indicating whether credential authentication is enabled.
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** verifiable credential authentication is disabled in the deployment configurations of the users-roles backend component\
    **WHEN** I invoke GET /tier1/v2/trustedIssuers/verifierServiceConfiguration\
    **THEN** I receive a 200 OK response\
    **AND** the response body returns the boolean value indicating whether credential authentication is enabled.
3. **GIVEN** I am an unauthenticated user\
    **WHEN** I invoke a GET /tier1/v2/trustedIssuers/verifierServiceConfiguration\
    **THEN** I receive a 401 Unauthorized response
4. **GIVEN** I am an authenticated user without T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/trustedIssuers/verifierServiceConfiguration\
    **THEN** I receive a 403 Forbidden response
5. **GIVEN** that I am an IT system administrator responsible for installing the users-roles backend component ^(1)^\
    **WHEN** I read the deployment documentation of the component\
    **THEN** I see the property to use to enable or disable the credential authentication login feature\
    **AND** I see that by default the feature is disabled

*(1) By default, this feature is disabled on the component, and should be enabled at deployment time by the IT Administrators installing the component into the agent (see last AC).*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

