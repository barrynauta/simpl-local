<!--
key: SIMPL-13953
type: Story
summary: "[API] Dataspace participant checks for active keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-06-04
updated: 2026-12-01
-->

# SIMPL-13953 - [API] Dataspace participant checks for active keypair

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-13953 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of a participant with the Tier 2 setup administration role (ONBOARDER_M)

**I want to**

check if the participant agent currently has an active keypair

**So that**

I can determine whether credential-related operations, such as renewal or CSR generation, are applicable

**Acceptance Criteria**:

1. **GIVEN** that I am an authenticated user with the ONBOARDER_M role\
    **AND** an active keypair is installed in the agent\
    **WHEN** I send a HEAD /keypairs/active request\
    **THEN** the API responds with 204 No Content if an active keypair is installed in the agent
2. **GIVEN** that I am an authenticated user with the ONBOARDER_M role\
    **AND** that there is no active keypair\
    **WHEN** I send a HEAD /keypairs/active request\
    **THEN** the API responds with 404 Not Found
3. **GIVEN** that I am an authenticated user without the ONBOARDER_M role\
    **WHEN** I attempt to check for the active keypair\
    **THEN** the API responds with 403 Forbidden
4. **GIVEN** that I am not authenticated\
    **WHEN** I attempt to check for the active keypair\
    **THEN** the API responds with 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

