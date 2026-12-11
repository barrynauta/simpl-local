<!--
key: SIMPL-27029
type: Epic
summary: Enable Tier1 authentication using Verifiable Credentials
status: Defined
priority: Low
epic_name: Enable Tier1 authentication using Verifiable Credentials
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
parents: [SIMPL-1743]
children: [SIMPL-28197, SIMPL-28204, SIMPL-30024, SIMPL-30031, SIMPL-30033, SIMPL-30035, SIMPL-30086, SIMPL-30088, SIMPL-30091, SIMPL-30092, SIMPL-30094, SIMPL-30103, SIMPL-30104, SIMPL-30319]
created: 2026-04-29
updated: 2026-12-01
-->

# SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials

> **Trace:** [BP03B · SIMPL-10766](../../../README.md) (L0) › [SIMPL-1281](../../README.md) (L1) › [SIMPL-1743](../README.md) (L2) › SIMPL-27029 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Enable Tier1 authentication using Verifiable Credentials**

<!-- field: description -->
## Description

***As a***

user with IT administrative role in a Participant organisation, in charge of setting up its Simpl-Open Agent and managing the identity provider services in the organisation,

***I want to***

configure the Trusted Issuers by registering their Decentralized Identifier (DID), credential schema, and required credential claims

***So that***

End-users holding a valid Verifiable Credential issued by those Trusted Issuers can authenticate in a Simpl-Open agent

**Acceptance Criteria**

1. **GIVEN** I am logged in as a user with IT administrative roles for operational management\
    **WHEN** I register a Trusted Issuer by providing their Decentralised Identifier (DID), credential schema, and required credential claims\
    **THEN** the Trusted Issuer configuration is validated and saved in the Tier 1 Authentication service
2. **GIVEN** a Trusted Issuer configuration is active\
    **WHEN** an End User attempts to authenticate by presenting a Verifiable Credential issued by that Trusted Issuer\
    **AND** the presented Verifiable Credential is successfully verified\
    **THEN** the End User is successfully authenticated into the Simpl-Open Agent

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1743 - Identity provider federation initialisation](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28197 - \[SSI TIER 1\] Configure Keycloak service provider federation with SSI Verifier Service](Story-SIMPL-28197/README.md) (Story)
- 🔗 [SIMPL-28204 - \[SSI TIER 1\] End-User logs in using Verifiable Credentials](Story-SIMPL-28204/README.md) (Story)
- 🔗 [SIMPL-30024 - \[UI\] Participant configures a new trusted issuer and VC for Tier 1 SSI Authentication](Story-SIMPL-30024/README.md) (Story)
- 🔗 [SIMPL-30031 - \[UI\] Participant lists trusted issuers for Tier 1 SSI Authentication](Story-SIMPL-30031/README.md) (Story)
- 🔗 [SIMPL-30033 - \[UI\] Participant updates a trusted issuer for Tier 1 SSI Authentication](Story-SIMPL-30033/README.md) (Story)
- 🔗 [SIMPL-30035 - \[UI\] Participant views the details of a trusted issuer for Tier1 SSI Authentication](Story-SIMPL-30035/README.md) (Story)
- 🔗 [SIMPL-30086 - \[API\] Store the trusted issuer configuration for accepted VCs](Story-SIMPL-30086/README.md) (Story)
- 🔗 [SIMPL-30088 - \[API\] Update the trusted issuer configuration for accepted VCs](Story-SIMPL-30088/README.md) (Story)
- 🔗 [SIMPL-30091 - \[API\] Delete a trusted issuer configuration for accepted VCs](Story-SIMPL-30091/README.md) (Story)
- 🔗 [SIMPL-30092 - \[API\] Update the status of a trusted issuer configuration for accepted VCs](Story-SIMPL-30092/README.md) (Story)
- 🔗 [SIMPL-30094 - \[API\] View the details of a trusted issuer configuration for accepted VCs](Story-SIMPL-30094/README.md) (Story)
- 🔗 [SIMPL-30103 - \[API\] View the list of a trusted issuer configurations for accepted VCs](Story-SIMPL-30103/README.md) (Story)
- 🔗 [SIMPL-30104 - \[API\] View the configured Verifier Service on the Participant Agent](Story-SIMPL-30104/README.md) (Story)
- 🔗 [SIMPL-30319 - \[IMPROVEMENT\]\[SSI TIER 1\] Keycloak service provider federation with SSI Verifier Service can loads the configuration from user-roles](Story-SIMPL-30319/README.md) (Story)

