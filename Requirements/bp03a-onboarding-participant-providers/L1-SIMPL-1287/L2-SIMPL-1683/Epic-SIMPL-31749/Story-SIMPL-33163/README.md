<!--
key: SIMPL-33163
type: Story
summary: "[API][IMPROVEMENT] Participant sets its public gateway url via Tier 2 communication"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-31749]
created: 2026-09-11
updated: 2026-12-01
-->

# SIMPL-33163 - [API][IMPROVEMENT] Participant sets its public gateway url via Tier 2 communication

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1683](../../README.md) (L2) › [SIMPL-31749](../README.md) (Epic) › SIMPL-33163 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story improves SIMPL-31485. It allows setting the organization agent's public URL. This API is used to share the public gateway URL of the participant with the authority via Tier 2 communication. This URL will be used for verifiable credential issuance to the participant.*

---

**As an**

Onboarded Simpl-Open participant

**I want to**

via API, set the public gateway url of my participant profile in the Governance Authority

**so that**

the Governance Authority can issue verifiable credentials to me, and other participants can retrieve the public gateway URL from the Governance Authority.

**Acceptance Criteria**

1. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Governance Authority\
    **WHEN** I send a PATCH /tier2/v2/participant request\
    **AND** the body of the request contains a publicGatewayUrl field with a valid url\
    **THEN** the API returns HTTP 200 OK\
    **AND** the participant profile is updated\
    **AND** the response contains the participant profile with the updated public gateway url
2. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **WHEN** I invoke PATCH /tier2/v2/participant\
    **AND** the body of the request does not contain a publicGatewayUrl\
    **THEN** I receive a HTTP 200 OK\
    **AND** the existing publicGatewayUrl remains unchanged
3. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Governance Authority\
    **AND**  the public gateway url is already set\
    **WHEN** I invoke PATCH /tier2/v2/participant\
    **AND** the body of the request contains a publicGatewayUrl field\
    **THEN** I receive a 409 Conflict
4. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **WHEN** I invoke PATCH /tier2/v2/participant\
    **AND** the body of the request contains a publicGatewayUrl field with an invalid url\
    **THEN** I receive a 400 Bad Request
5. **GIVEN** I am a participant agent\
    **AND** I am NOT authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **WHEN** I invoke PATCH /tier2/v2/participant\
    **THEN** I receive a 401 Unauthorized response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31749 - Governance Authority issues credentials to approved data space participant (Extension)](../README.md) (Epic)

