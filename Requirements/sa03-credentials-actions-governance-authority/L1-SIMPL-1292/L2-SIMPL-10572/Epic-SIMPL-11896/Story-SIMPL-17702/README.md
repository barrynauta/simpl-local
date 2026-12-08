<!--
key: SIMPL-17702
type: Story
summary: "[API] Dataspace Governance Authority user retrieves a participant's automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11896]
created: 2025-09-03
updated: 2026-12-01
-->

# SIMPL-17702 - [API] Dataspace Governance Authority user retrieves a participant's automatic renewal configuration

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11896](../README.md) (Epic) › SIMPL-17702 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority end user with the IATTR_M (Tier 2 identity attributes manager) role

**I want to**

via an API, retrieve the automatic renewal configuration for a specific participant

**So that**

I can review whether automatic renewal is enabled for that participant and, if applicable, how many days before credential expiry their renewal is configured to occur

**Acceptance Criteria:**

1. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a valid UUID as participantId\
    **WHEN** I send a GET /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response body contains a JSON object with at least:\
    *enabled:* boolean, stating whether automatic renewal is enabled for the participant\
    *customRenewal:* object, containing at least:\
    *daysBeforeRenewal:* integer, number of days before expiry when automatic renewal is performed
2. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a valid UUID as participantId\
    **AND** there is no automatic renewal configuration for the specific participant\
    **WHEN** I send a GET /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 404 Not Found
3. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a participantId that is not a valid UUID\
    **WHEN** I send a GET /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 400 Bad Request
4. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a valid UUID format for participantId that does not correspond to any participant\
    **WHEN** I send a GET /participants/ {participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 404 Not Found
5. **GIVEN** that I am not authenticated\
    **WHEN** I send a GET /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 401 Unauthorized
6. **GIVEN** that I am authenticated but do not have the IATTR_M role\
    **WHEN** I send a GET /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 403 Forbidden

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11896 - Dataspace Governance Authority - Setting up auto renewal policy for credentials](../README.md) (Epic)

