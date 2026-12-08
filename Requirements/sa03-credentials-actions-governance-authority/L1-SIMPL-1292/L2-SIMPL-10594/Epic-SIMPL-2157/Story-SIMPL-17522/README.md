<!--
key: SIMPL-17522
type: Story
summary: "[API] Dataspace Participant agent retrieves current agent participant details"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-08-28
updated: 2026-12-01
-->

# SIMPL-17522 - [API] Dataspace Participant agent retrieves current agent participant details

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-17522 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

dataspace agent

**I want to**

via an API, request information about the participant linked to this agent

**So that**

I can obtain the participant's organisation and identifiers to validate their identity and be sure of the peer identity

**Acceptance Criteria:**

1. **GIVEN** the caller is an internal service within the participant agent\
    **WHEN** it sends a GET /participant request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response body contains a JSON object with at least the following fields:\
    *id:* the unique UUID of the participant\
    *organization:* the name of the organisation represented by the participant\
    *authorityCreationTimestamp:* the timestamp of participant creation\
    *authorityUpdateTimestamp:* the timestamp of the last update
2. **GIVEN** the caller is an internal service within the participant agent\
    **AND** no participant is currently linked to the agent\
    **WHEN** it sends a GET /participant request\
    **THEN** the API returns HTTP 404 Not Found

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

