<!--
key: SIMPL-17705
type: Story
summary: "[API] Dataspace Governance Authority user creates a participant's automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11896]
created: 2025-09-03
updated: 2026-12-01
-->

# SIMPL-17705 - [API] Dataspace Governance Authority user creates a participant's automatic renewal configuration

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11896](../README.md) (Epic) › SIMPL-17705 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority end user with the IATTR_M (Tier 2 identity attributes manager) role

**I want to**

via an API create (enable and/or customize) the automatic renewal configuration for a specific participant

**So that**

I can ensure their credentials are renewed automatically a defined number of days before expiry

**Acceptance Criteria:**

1. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a valid UUID as participantId\
    **AND** I include a valid JSON body containing the enabled boolean flag or the days before renewal value\
    **WHEN** I send a POST /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 201 Created\
    **AND** the response body contains a JSON object with at least:\
    *enabled:* boolean, whether automatic renewal is enabled for the participant\
    *customRenewal:* object (optional when enabled is true and default applies) containing at least:\
      *daysBeforeRenewal:* integer, number of days before expiry when automatic renewal is performed\
    **AND** the automatic renewal configuration for the specified participant is stored for future retrieval
2. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a valid UUID participantId that does not correspond to any participant\
    **WHEN** I send a POST /participants/ {participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 404 Not Found
3. **GIVEN** that I am not authenticated\
    **WHEN** I send a POST /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 401 Unauthorized
4. **GIVEN** that I am authenticated but do not have the IATTR_M role\
    **WHEN** I send a POST /participants/ {participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 403 Forbidden
5. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide an invalid participantId (e.g., not a UUID) or an invalid request body (e.g., missing required fields or wrong types)\
    **WHEN** I send a POST /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 400 Bad Request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11896 - Dataspace Governance Authority - Setting up auto renewal policy for credentials](../README.md) (Epic)

