<!--
key: SIMPL-33146
type: Story
summary: "[API][IMPROVEMENT] Governance Authority returns participant public gateway url via Tier 2 communication"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-31749]
created: 2026-09-11
updated: 2026-12-01
-->

# SIMPL-33146 - [API][IMPROVEMENT] Governance Authority returns participant public gateway url via Tier 2 communication

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1683](../../README.md) (L2) › [SIMPL-31749](../README.md) (Epic) › SIMPL-33146 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This API improves SIMPL-17496 and allows to retrieve a participant public gateway url address. The participant public gateway url can be provided during the credential installation step and then updated via Tier 2 communication by the participant itself.*

---

**As an**

Onboarded Simpl-Open participant

**I want to**

Retrieve a Participant *public gateway url* address from the Governance Authority

**So that**

I can use the *public gateway url* to reach out to other participants

**Acceptance Criteria**

1. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Governance Authority\
    **AND** the participant *public gateway url* has been provided by the participant\
    **WHEN** I send a GET tier2/v2/participants/{participantId} request\
    **AND** I provide a valid UUID participantId\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response contains the *public gateway url* for the participant
2. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Governance Authority\
    **AND** the participant *public gateway url* has **not** been provided yet by the participant\
    **WHEN** I send a GET tier2/v2/participants/{participantId} request\
    **AND** I provide a valid UUID participantId\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response does **not** contain the *public gateway url* for the participant

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31749 - Governance Authority issues credentials to approved data space participant (Extension)](../README.md) (Epic)

