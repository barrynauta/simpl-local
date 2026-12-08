<!--
key: SIMPL-18664
type: Story
summary: "[API][IMPROVEMENT] Participant provides a reason when uploading a credential"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
components: [IAA]
parents: [SIMPL-16064]
created: 2025-09-24
updated: 2026-12-01
-->

# SIMPL-18664 - [API][IMPROVEMENT] Participant provides a reason when uploading a credential

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-16064](../README.md) (Epic) › SIMPL-18664 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story extends SIMPL-17311, which originally defined the API for installing a credential into a participant agent. The present improvement introduces the ability to include a “reason” field in the same API call*

**As a**

user of the Tier 2 setup administration role (ONBOARDER_M)

**I want to**

include a mandatory free-text reason when I install a credential

**So that**

the install action is accompanied by a human explanation written to the process output

**Acceptance Criteria:**

1. **GIVEN** I am authenticated with role ONBOARDER_M\
    **WHEN** I send POST /credentials\
    **AND** I send a JSON body containing the credential content (PEM)\
    **AND** I include the mandatory field reason (string, max 1024 characters)\
    **THEN** the API returns 204 No Content\
    **AND** a structured log line is written to the process output so that logs ingestion mechanisms shall capture the log\
    **AND** the log contains:
    1. the upload/install action
    2. the reason provided in the body
    3. the timestamp of when the log is written
2. **GIVEN** I am authenticated with role ONBOARDER_M\
    **WHEN** I send POST /credentials\
    **AND** the reason field is longer than 1024 characters\
    **OR** the reason field is missing\
    **THEN** the API returns 400 Bad Request.
3. **GIVEN** I am unauthenticated\
    **WHEN** I send POST /credentials\
    **THEN** I receive 401 Unauthorized.
4. **GIVEN** I am authenticated without the ONBOARDER_M role\
    **WHEN** I send POST /credentials\
    **THEN** I receive 403 Forbidden.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16064 - Participant logs credential actions](../README.md) (Epic)

