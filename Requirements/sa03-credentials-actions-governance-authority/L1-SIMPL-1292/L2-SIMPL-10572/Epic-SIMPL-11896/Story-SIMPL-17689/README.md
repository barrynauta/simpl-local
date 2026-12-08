<!--
key: SIMPL-17689
type: Story
summary: "[API] Dataspace Governance Authority user updates the default automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11896]
created: 2025-09-02
updated: 2026-12-02
-->

# SIMPL-17689 - [API] Dataspace Governance Authority user updates the default automatic renewal configuration

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11896](../README.md) (Epic) › SIMPL-17689 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority end user with the IATTR_M (Tier 2 identity attributes manager) role

**I want to**

via API update the default automatic renewal configuration for participants

**So that**

I can adjust how many days before credential expiry the automatic renewal process will be triggered by default

**Acceptance Criteria:**

1. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a valid JSON body\
    **WHEN** I send a PUT /participants/automaticRenewal request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response body contains a JSON object with at least:\
    *daysBeforeRenewal*: integer, number of days before expiry when automatic renewal is performed (maximum: 1830 minimum: 0)\
    **AND** the updated values are stored for future retrieval
2. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide an invalid request body (e.g., missing or non-integer daysBeforeRenewal)\
    **WHEN** I send a PUT /participants/automaticRenewal request\
    **THEN** the API returns HTTP 400 Bad Request
3. **GIVEN** that I am not authenticated\
    **WHEN** I send a PUT /participants/automaticRenewal request\
    **THEN** the API returns HTTP 401 Unauthorized
4. **GIVEN** that I am authenticated but do not have the IATTR_M role\
    **WHEN** I send a PUT /participants/automaticRenewal request\
    **THEN** the API returns HTTP 403 Forbidden

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11896 - Dataspace Governance Authority - Setting up auto renewal policy for credentials](../README.md) (Epic)

