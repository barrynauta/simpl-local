<!--
key: SIMPL-18825
type: Story
summary: "[API] Participant Tier 2 administrator sets the participant's automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-10-01
updated: 2026-12-01
-->

# SIMPL-18825 - [API] Participant Tier 2 administrator sets the participant's automatic renewal configuration

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-18825 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 setup administration role (ONBOARDER_M)

**I want to**

via an API, enable or disable the automatic installation of newer valid credentials for my participant

**So that**

the participant's agent renews credentials automatically when allowed, or only manually when disabled

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** I provide a valid JSON body\
    **WHEN** I send a PATCH /automaticRenewal request\
    **THEN** the API returns HTTP 202 Accepted\
    **AND** the response body reflects the new value set.\
    **AND** the value is stored for future retrieval
2. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** I send the same value currently configured (idempotent update)\
    **WHEN** I send a PATCH /automaticRenewal request\
    **THEN** the API returns HTTP 202 Accepted\
    **AND** the response body still reflects the (unchanged) value of set.
3. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **AND** I provide an invalid request body\
    **WHEN** I send a PATCH /automaticRenewal request\
    **THEN** the API returns HTTP 400 Bad Request
4. **GIVEN** I am an authenticated user without the ONBOARDER_M role\
    **WHEN** I send a PATCH /automaticRenewal request\
    **THEN** the API returns HTTP 403 Forbidden
5. **GIVEN** I am not authenticated\
    **WHEN** I send a PATCH /automaticRenewal request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

