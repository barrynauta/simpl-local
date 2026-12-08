<!--
key: SIMPL-17707
type: Story
summary: "[API] Dataspace Governance Authority user updates a participant's automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11896]
created: 2025-09-03
updated: 2026-12-01
-->

# SIMPL-17707 - [API] Dataspace Governance Authority user updates a participant's automatic renewal configuration

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11896](../README.md) (Epic) › SIMPL-17707 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority end user with the IATTR_M (Tier 2 identity attributes manager) role

**I want to**

via an API update (enable/disable and/or customize) the automatic renewal configuration for a specific participant

**So that**

I can control whether their credentials renew automatically and how many days before expiry this happens

**Acceptance Criteria:**

1. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a valid UUID as participantId\
    **AND** I include a valid JSON body containing the enabled boolean flag or the days before renewal value\
    **WHEN** I send a PUT /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response body contains a JSON object with at least:\
    enabled: boolean, whether automatic renewal is enabled for the participant\
    customRenewal: object (optional if defaults apply or if disabled) containing at least:\
      daysBeforeRenewal: integer, number of days before expiry when automatic renewal is performed
2. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide an invalid participantId (e.g., not a UUID) or an invalid request body (e.g., missing required fields or wrong types)\
    **WHEN** I send a PUT /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 400 Bad Request
3. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a valid UUID participantId that does not correspond to any participant\
    **WHEN** I send a PUT /participants/ {participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 404 Not Found
4. **GIVEN** that I am not authenticated\
    **WHEN** I send a PUT /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 401 Unauthorized
5. **GIVEN** that I am authenticated but do not have the IATTR_M role\
    **WHEN** I send a PUT /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 403 Forbidden

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11896 - Dataspace Governance Authority - Setting up auto renewal policy for credentials](../README.md) (Epic)

