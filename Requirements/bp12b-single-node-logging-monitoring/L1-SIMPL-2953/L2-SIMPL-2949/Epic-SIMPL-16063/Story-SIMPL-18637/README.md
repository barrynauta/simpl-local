<!--
key: SIMPL-18637
type: Story
summary: "[API][IMPROVEMENT] Dataspace Governance Authority provides a reason when issuing a credential"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-16063]
created: 2025-09-23
updated: 2026-12-01
-->

# SIMPL-18637 - [API][IMPROVEMENT] Dataspace Governance Authority provides a reason when issuing a credential

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-16063](../README.md) (Epic) › SIMPL-18637 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story extends SIMPL-14440, which originally defined the API for issuing a credential to a participant. The present improvement introduces the ability to include a “reason” field in the same API call.*

**As a**

user of Dataspace Governance Authority with the Tier 2 identity attributes manager role (IATTR_M)

**I want to**

include a mandatory free-text reason when I issue a credential for a participant

**So that**

the issuance action is accompanied by a human explanation and is logged to standard output

**Acceptance Criteria:**

1. **GIVEN** I am authenticated with the role IATTR_M\
    **AND** the participant with the specified participantId exists\
    **WHEN** I send POST /participants/{participantId}/credentials\
    **AND** I send a JSON body containing a mandatory field reason (string max 1024 characters)\
    **THEN** the API returns 200 OK\
    **AND** a structured log line is written to the process output so that logs ingestion mechanisms shall capture the log\
    **AND** the log contains:
    1. the issuance action
    2. the participantId
    3. the reason in the body
    4. the timestamp of when the log is written
2. **GIVEN** I am authenticated with the role IATTR_M\
    **AND** the participant with the specified participantId exists\
    **WHEN** I send POST /participants/{participantId}/credentials\
    **AND** the reason field is longer than 1024 characters\
    **OR** the reason field is not present\
    **THEN** the API returns 400 Bad Request
3. **GIVEN** I am authenticated with the role IATTR_M\
    **AND** the specified participantId is not a valid UUID\
    **WHEN** I send POST /participants/{participantId}/credentials\
    **THEN** I receive 400 Bad Request.
4. **GIVEN** I am authenticated with the role IATTR_M\
    **AND** the participant does not exist\
    **WHEN** I send POST /participants/{participantId}/credentials\
    **THEN** I receive 404 Not Found.
5. **GIVEN** I am unauthenticated\
    **WHEN** I send POST /participants/{participantId}/credentials\
    **THEN** I receive 401 Unauthorized.
6. **GIVEN** that I am an authenticated user without the IATTR_M role\
    **WHEN** I send POST /participants/{participantId}/credentials\
    **THEN** I receive 403 Forbidden.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16063 - Governance Authority logs credential actions](../README.md) (Epic)

