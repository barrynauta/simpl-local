<!--
key: SIMPL-18823
type: Story
summary: "[API] Participant Tier 2 administrator retrieves the participant's automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-10-01
updated: 2026-12-01
-->

# SIMPL-18823 - [API] Participant Tier 2 administrator retrieves the participant's automatic renewal configuration

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-18823 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 setup administration role (ONBOARDER_M)

**I want to**

via an API, read whether automatic installation of newer valid credentials is enabled for my participant

**So that**

I can verify the renewal behavior of the participant's installed credentials

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send a GET /automaticRenewal request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response body contains a boolean property:
    - set (boolean) - true if the automatic renewal is enabled, false otherwise.
2. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** no explicit configuration was previously set for the participant\
    **WHEN** I send a GET /automaticRenewal request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response body contains the property "set" to false.
3. **GIVEN** I am an authenticated user without the ONBOARDER_M role\
    **WHEN** I send a GET /automaticRenewal request\
    **THEN** the API returns HTTP 403 Forbidden
4. **GIVEN** I am not authenticated\
    **WHEN** I send a GET /automaticRenewal request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

