<!--
key: SIMPL-18656
type: Story
summary: "[API][IMPROVEMENT] Dataspace Governance Authority provides a reason when creating a participant's automatic renewal configuration"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
components: [IAA]
parents: [SIMPL-16063]
created: 2025-09-23
updated: 2026-12-01
-->

# SIMPL-18656 - [API][IMPROVEMENT] Dataspace Governance Authority provides a reason when creating a participant's automatic renewal configuration

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-16063](../README.md) (Epic) › SIMPL-18656 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story extends SIMPL-17705, which originally defined the API for creating the automatic renewal configuration for a participant. The present improvement introduces the ability to include an optional “reason” field in the same API call.*

**As a**

user of Dataspace Governance Authority with the Tier 2 identity attributes manager role (IATTR_M)

**I want to**

optionally include a free-text reason when I create a participant's automatic renewal configuration

**So that**

the creation action is accompanied by a human explanation and is logged to standard output

**Acceptance Criteria:**

1. **GIVEN** I am authenticated with the role IATTR_M\
    **AND** the participant with the specified participantId exists\
    **WHEN** I send POST /participants/{participantId}/automaticRenewal\
    **AND** I send a JSON body containing the automatic renewal configuration\
    **AND** I include an optional field reason (string max 1024 characters)\
    **THEN** the API returns 201 Created with the standard ParticipantAutomaticRenewalConfiguration body\
    **AND** a structured log line is written to the process output so that logs ingestion mechanisms shall capture the log\
    **AND** the log contains:
    1. the creation action
    2. the participantId
    3. the reason provided in the body
    4. the timestamp of when the log is written
2. **GIVEN** I am authenticated with the role IATTR_M\
    **AND** the participant with the specified participantId exists\
    **WHEN** I send POST /participants/ {participantId}/automaticRenewal\
    **AND** I omit reason from the request body or send it as an empty string\
    **THEN** the API returns 201 Created\
    **AND** a structured log line is written to the process output so that logs ingestion mechanisms shall capture the log\
    **AND** the log contains:
    1. the creation action
    2. the participantId
    3. "-" as the reason
    4. the timestamp of when the log is written
3. **GIVEN** I am authenticated with the role IATTR_M\
    **AND** the participant with the specified participantId exists\
    **WHEN** I send POST /participants/{participantId}/automaticRenewal\
    **AND** the reason field is longer than 1024 characters\
    **THEN** the API returns 400 Bad Request.
4. **GIVEN** I am authenticated with the role IATTR_M\
    **WHEN** I send POST /participants/{participantId}/automaticRenewal\
    **AND** the specified participantId is not a valid UUID\
    **THEN** I receive 400 Bad Request.
5. **GIVEN** I am authenticated with the role IATTR_M\
    **WHEN** I send POST /participants/{participantId}/automaticRenewal\
    **AND** the participant does not exist\
    **THEN** I receive 404 Not Found.
6. **GIVEN** I am unauthenticated\
    **WHEN** I send POST /participants/ {participantId}\
    /automaticRenewal\
    **THEN** I receive 401 Unauthorized.
7. **GIVEN** I am authenticated without the IATTR_M role\
    **WHEN** I send POST /participants/{participantId}/automaticRenewal\
    **THEN** I receive 403 Forbidden.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16063 - Governance Authority logs credential actions](../README.md) (Epic)

