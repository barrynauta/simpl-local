<!--
key: SIMPL-17688
type: Story
summary: "[API] Dataspace Participant agent creates the default automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11896]
created: 2025-09-02
updated: 2026-12-02
-->

# SIMPL-17688 - [API] Dataspace Participant agent creates the default automatic renewal configuration

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11896](../README.md) (Epic) › SIMPL-17688 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story defines the behavior of the APIs used by the Identity Provider microservice to manage the default automatic renewal configuration. These APIs are invoked exclusively during the deployment process of the microservice to ensure that the system always maintains a consistent default value for credential renewal. Its scope is limited to the automated creation and deletion of the default configuration as part of the controlled deployment lifecycle described in SIMPL-19294*

**As a**

a dataspace agent component

**I want to**

via an API, create the default automatic renewal configuration for all participants who have automatic renewal enabled

**So that**

the platform knows how many days before credential expiry the automatic renewal should be triggered by default

**Acceptance Criteria:**

1. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **AND** I provide a valid JSON body\
    **WHEN** I send a POST /participants/automaticRenewal request\
    **AND** the request payload contains the days before renewal value (maximum: 1830 minimum: 0)\
    **THEN** the API returns HTTP 201 Created\
    **AND** the response body echoes the stored configuration\
    **AND** the default automatic renewal value is stored in the system for future retrieval
2. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **AND** my request body is invalid (e.g., missing daysBeforeRenewal or not an integer)\
    **WHEN** I send a POST /participants/automaticRenewal request\
    **THEN** the API returns HTTP 400 Bad Request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11896 - Dataspace Governance Authority - Setting up auto renewal policy for credentials](../README.md) (Epic)

