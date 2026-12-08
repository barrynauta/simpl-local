<!--
key: SIMPL-17710
type: Story
summary: "[API]  Dataspace Governance Authority user deletes a participant's automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11896]
created: 2025-09-03
updated: 2026-12-01
-->

# SIMPL-17710 - [API]  Dataspace Governance Authority user deletes a participant's automatic renewal configuration

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11896](../README.md) (Epic) › SIMPL-17710 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority end user with the IATTR_M (Tier 2 identity attributes manager) role

**I want to**

via an API, delete the automatic renewal configuration for a specific participant

**So that**

I can remove their custom settings and ensure that the automatic renewal is disabled for the specified participant

**Acceptance Criteria:**

1. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a valid UUID as participantId\
    **WHEN** I send a DELETE /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 204 No Content\
    **AND** the participant's automatic renewal configuration is removed from the system\
    **AND** the participant's automatic renewal is disabled
2. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a participantId that is not a valid UUID\
    **WHEN** I send a DELETE /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 400 Bad Request\
    **AND** the system status is not altered
3. **GIVEN** that I am an authenticated user with the IATTR_M role\
    **AND** I provide a valid UUID participantId that does not correspond to any participant\
    **WHEN** I send a DELETE /participants/ {participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 404 Not Found\
    **AND** the system status is not altered
4. **GIVEN** that I am not authenticated\
    **WHEN** I send a DELETE /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 401 Unauthorized
5. **GIVEN** that I am authenticated but do not have the IATTR_M role\
    **WHEN** I send a DELETE /participants/{participantId}/automaticRenewal request\
    **THEN** the API returns HTTP 403 Forbidden

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11896 - Dataspace Governance Authority - Setting up auto renewal policy for credentials](../README.md) (Epic)

