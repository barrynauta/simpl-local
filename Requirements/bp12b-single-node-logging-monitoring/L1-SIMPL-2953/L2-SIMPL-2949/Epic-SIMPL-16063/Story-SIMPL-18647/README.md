<!--
key: SIMPL-18647
type: Story
summary: "[API][IMPROVEMENT] Dataspace Governance Authority provides a reason when changing a credential status"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-16063]
created: 2025-09-23
updated: 2026-12-01
-->

# SIMPL-18647 - [API][IMPROVEMENT] Dataspace Governance Authority provides a reason when changing a credential status

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-16063](../README.md) (Epic) › SIMPL-18647 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story extends SIMPL-14442, which originally defined the API for changing a credential’s status. The present improvement introduces the ability to include a “reason” field in the same API call.*

**As a**

user of Dataspace Governance Authority with the Tier 2 identity attributes manager role (IATTR_M)

**I want to**

include a mandatory free-text reason when I change the status of a credential

**So that**

the status-change action is accompanied by a human explanation and is logged to standard output

**Acceptance Criteria:**

1. **GIVEN** I am authenticated with the role IATTR_M\
    **AND** the credential with the specified credentialId exists\
    **WHEN** I send PATCH /credentials/{credentialId}\
    **AND** I send a JSON body with status set to one of SUSPENDED, REVOKED, or VALID\
    **AND** I include the "reason" field (string max 1024 characters)\
    **THEN** the API returns 200 OK\
    **AND** a structured log line is written to the process output so that logs ingestion mechanisms shall capture the log\
    **AND** the log contains:
    1. the status-change action (derived from the new status: SUSPEND, REVOKE, REACTIVATE)
    2. the participantId associated with the credential
    3. the reason provided in the request body
    4. the timestamp of when the log is written
2. **GIVEN** I am authenticated with role IATTR_M\
    **WHEN** I send PATCH /credentials/ {credentialId}\
    **AND** the reason field is longer than 1024 characters\
    **OR** the reason field is missing\
    **THEN** the API returns 400 Bad Request.
3. **GIVEN** I am authenticated with role IATTR_M\
    **WHEN** I send PATCH /credentials/{credentialId}\
    **AND** the credentialId is not valid (malformed identifier)\
    **THEN** I receive 400 Bad Request.
4. **GIVEN** I am authenticated with role IATTR_M\
    **WHEN** I send PATCH /credentials/{credentialId}\
    **AND** the credential does not exist\
    **THEN** I receive 404 Not Found.
5. **GIVEN** I am unauthenticated\
    **WHEN** I send PATCH /credentials/{credentialId}\
    **THEN** I receive 401 Unauthorized.
6. **GIVEN** I am authenticated without the IATTR_M role\
    **WHEN** I send PATCH /credentials/ {credentialId}\
    **THEN** I receive 403 Forbidden.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16063 - Governance Authority logs credential actions](../README.md) (Epic)

