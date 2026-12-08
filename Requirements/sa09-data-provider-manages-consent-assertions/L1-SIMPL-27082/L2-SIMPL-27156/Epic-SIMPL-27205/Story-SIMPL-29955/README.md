<!--
key: SIMPL-29955
type: Story
summary: "[API][IMPROVEMENT] Data provider configures the maximum amount of metadata key-value pairs for a consent assertion"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27205]
created: 2026-07-08
updated: 2026-12-01
-->

# SIMPL-29955 - [API][IMPROVEMENT] Data provider configures the maximum amount of metadata key-value pairs for a consent assertion

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-27082](../../../README.md) (L1) › [SIMPL-27156](../../README.md) (L2) › [SIMPL-27205](../README.md) (Epic) › SIMPL-29955 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open Platform Administrator responsible for operating and configuring the Consent Management backend

**I want to**

configure a maximum size limit for the metadata key-value pair list on consent assertions

**So that**

the size of metadata remains within acceptable bounds and does not impact system performance or log manageability.

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the PATCH /tier1/v1/consentAssertions/{consentAssertionId} API\
    **AND** the key-value metadata list length is greater than the configured max size\
    **THEN** I obtain a 400 Bad Request\
    **AND** the response contains a message stating "Maximum number of keypairs allowed is X"
2. **GIVEN** I am an authenticated user with the Consent Manager role (CONSENT_M)\
    **WHEN** I invoke the POST /tier1/v1/consentAssertions API\
    **AND** the key-value metadata list length is greater than the configured max size\
    **THEN** I obtain a 400 Bad Request\
    **AND** the response contains a message stating "Maximum number of keypairs allowed is X"
3. The consent.metadata.max-size property must be documented in the component properties documentation and must have a default of 10 items.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27205 - Data Provider consults and updates consent assertions](../README.md) (Epic)

