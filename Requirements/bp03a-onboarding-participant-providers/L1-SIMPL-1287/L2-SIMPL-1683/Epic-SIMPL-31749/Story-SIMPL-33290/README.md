<!--
key: SIMPL-33290
type: Story
summary: "[API] Participant agent retrieve ParticipantCredential in Tier2 (mtls)"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-31749]
created: 2026-09-14
updated: 2026-12-01
-->

# SIMPL-33290 - [API] Participant agent retrieve ParticipantCredential in Tier2 (mtls)

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1683](../../README.md) (L2) › [SIMPL-31749](../README.md) (Epic) › SIMPL-33290 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Data space participant

**I want to**

via API, retrieve the ParticipantCredential in Tier 2 (mtls)

**So that**

I can use it for Tier 2 communication with other Data space participants

**Acceptance Criteria**

1. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **WHEN** I send a POST /tier2/v2/participant/participantCredential/refresh request\
    **THEN** I receive a 200 OK response\
    **AND** the response payload contains the existing valid ParticipantCredential in vc+jwt format
2. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **WHEN** I send a POST /tier2/v2/participant/participantCredential/refresh request\
    **AND** the public gateway URL has not been shared yet with the Governance Authority (i.e. the information is not available to the authority)\
    **THEN** I receive a 400 BadRequest response
3. **GIVEN** I am a participant agent\
    **AND** I am NOT authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **WHEN** I invoke POST /tier2/v2/participant/participantCredential/refresh request\
    **THEN** I receive a 401 Unauthorized response
4. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **WHEN** I send a POST /tier2/v2/participant/participantCredential/refresh request\
    **AND** a ParticipantCredential has not been issued yet for this participant or needs a refresh\
    **AND** the authentication provider service returns an invalid response (anything other than the expected 200 or 201)\
    **THEN** I receive a 502 Bad Gateway response
5. **GIVEN** I am a participant agent\
    **AND** I am authenticated via mTLS using a valid certificate issued by the Dataspace Governance Authority\
    **WHEN** I send a POST /tier2/v2/participant/participantCredential/refresh request\
    **AND** a ParticipantCredential has not been issued yet for this participant or needs a refresh\
    **AND** the authentication provider service does not respond\
    **THEN** I receive a 504 Gateway Timeout response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31749 - Governance Authority issues credentials to approved data space participant (Extension)](../README.md) (Epic)

