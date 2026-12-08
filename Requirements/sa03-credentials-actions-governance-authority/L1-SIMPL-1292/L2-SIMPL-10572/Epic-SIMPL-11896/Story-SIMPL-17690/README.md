<!--
key: SIMPL-17690
type: Story
summary: "[API] Dataspace Participant agent deletes the default automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11896]
created: 2025-09-02
updated: 2026-12-01
-->

# SIMPL-17690 - [API] Dataspace Participant agent deletes the default automatic renewal configuration

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11896](../README.md) (Epic) › SIMPL-17690 (Story)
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

via an API, delete the default automatic renewal configuration for participants

**So that**

I can remove the global automatic renewal rule and ensure that only participant-specific configurations are applied

**Acceptance Criteria:**

1. **GIVEN** the caller is an internal service within the participant agent (not via a Tier 1 gateway)\
    **WHEN** I send a DELETE /participants/automaticRenewal request\
    **THEN** the API returns HTTP 204 No Content\
    **AND** the default automatic renewal value is removed from the system

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11896 - Dataspace Governance Authority - Setting up auto renewal policy for credentials](../README.md) (Epic)

