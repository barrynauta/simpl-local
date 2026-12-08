<!--
key: SIMPL-33154
type: Story
summary: "[API][IMPROVEMENT] Participant retrieves other participants' public gateway url (Tier1)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-31749]
created: 2026-09-11
updated: 2026-12-01
-->

# SIMPL-33154 - [API][IMPROVEMENT] Participant retrieves other participants' public gateway url (Tier1)

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1683](../../README.md) (L2) › [SIMPL-31749](../README.md) (Epic) › SIMPL-33154 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This API improves SIMPL-17517, and allows retrieving participant public gateway url via Tier1 API. This API is a tier 1 proxy to the Tier 2 API enhanced in SIMPL-33146.*

---

**As a**

dataspace agent component

**I want to**

Retrieve a Participant public gateway url

**So that**

I can use the public gateway url to reach out to other participants

**Acceptance Criteria:**

1. **GIVEN** I am a dataspace agent component\
    **AND** my agent has a valid certificate issued by the Dataspace Governance Authority \
    **AND** the participant public gateway url has been provided by the other participant\
    **WHEN** I send a GET tier1/v2/participants/{participantId} request\
    **AND** I provide a valid UUID participantId\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response contains the public gateway url for the participant
2. **GIVEN** I am a dataspace agent component\
    **AND** my agent has a valid certificate issued by the Dataspace Governance Authority \
    **AND** the participant public gateway url has **not** been provided yet by the other participant\
    **WHEN** I send a GET tier1/v2/participants/{participantId} request\
    **AND** I provide a valid UUID participantId\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response does **not** contain the public gateway url for the participant
3. **GIVEN** I am a dataspace agent component\
    **AND** my participant does not have a valid active credential\
    **WHEN** I invoke a GET tier1/v2/participants/{participantId}\
    **THEN** I obtain a 422 Unprocessable Entity\
    **AND** the body of the response contains "Participant is not onboarded. Participant profile cannot be retrieved."

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31749 - Governance Authority issues credentials to approved data space participant (Extension)](../README.md) (Epic)

