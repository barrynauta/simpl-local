<!--
key: SIMPL-17311
type: Story
summary: "[API] Participant installs a credential"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-08-21
updated: 2026-12-01
-->

# SIMPL-17311 - [API] Participant installs a credential

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-17311 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story outlines the adaptation and migration of the v1 API implementation to v2, based on guidelines derived from the API definition tasks. Linked to this, there are the API definition tasks that explain what this API will substitute.*

**As a**

user of the Tier 2 setup administration role (ONBOARDER_M)

**I want to**

via an API, install an X.509 credential (in PEM format) for my participant

**So that**

the participant can authenticate and operate in the dataspace with an up-to-date credential

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send a POST /credentials containing a valid PEM-encoded X.509 certificate\
    **THEN** the API returns 204 No Content\
    **AND** the credential is uploaded and installed for my participant.
2. **GIVEN** I am an authenticated user with the ONBOARDER_M role\
    **WHEN** I send POST /credentials\
    **AND** the request body is empty\
    **OR** is not containing a valid PEM-encoded X.509 certificate\
    **THEN** the API returns 400 Bad Request
3. **GIVEN** I am an unauthenticated caller\
    **WHEN** I send POST /credentials\
    **THEN** the API returns 401
4. **GIVEN** I am an authenticated user without the ONBOARDER_M role\
    **WHEN** I send POST /credentials\
    **THEN** the API returns 403 Forbidden

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

