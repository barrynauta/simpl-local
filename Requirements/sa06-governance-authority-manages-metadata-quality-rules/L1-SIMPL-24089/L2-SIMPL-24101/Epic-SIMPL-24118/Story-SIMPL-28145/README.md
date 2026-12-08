<!--
key: SIMPL-28145
type: Story
summary: "[API Implementation] Governance Authority delete a complete Metadata Quality Profile"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
parents: [SIMPL-24118]
created: 2026-05-28
updated: 2026-12-01
-->

# SIMPL-28145 - [API Implementation] Governance Authority delete a complete Metadata Quality Profile

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24089](../../../README.md) (L1) › [SIMPL-24101](../../README.md) (L2) › [SIMPL-24118](../README.md) (Epic) › SIMPL-28145 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority End User,

**I want to** delete a complete Metadata Quality Profile via UI or API in Schema Manager,

**so that** obsolete profile definitions are removed as one governed artifact.

##### Technical Details:

- Successful deletion removes only the selected profile and returns explicit confirmation
- Authorization is mandatory for delete operations; unauthorized requests return authorization errors
- Requests for non-existent profiles return a not-found style error with non-sensitive details
- Individual rule deletion is not supported as a standalone delete operation; rule changes are handled through profile update and new version publication
- Consistency validation is executed for profile deletion requests; operations that would leave the platform in an invalid state are rejected
- Error responses use non-sensitive codes and descriptions to support troubleshooting without exposing internals
- \[https://code.europa.eu/simpl/simpl-open/data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-be/-/blob/develop/openapi/tier1-gateway/t1-schema-openapi.yaml?ref_type=heads\]
- Realm role GA_SCHEMA_ADMIN is required in the authentication token.

##### Acceptance Criteria

##### AC1

**Given** I request deletion of an existing Metadata Quality Profile

**When** Schema Manager processes the deletion

**Then** the selected Metadata Quality Profile is removed

**And** Simpl-Open confirms successful deletion.

##### AC2

**Given** I am not authorized to manage metadata quality governance

**When** I attempt to delete a Metadata Quality Profile

**Then** Simpl-Open returns an authorization error.

##### AC3

**Given** I request deletion of a Metadata Quality Profile that does not exist

**When** Schema Manager validates the request

**Then** deletion is rejected

**And** an error is returned with a non-sensitive code and description indicating the profile was not found.

##### -AC4-

-**Given** I attempt to delete the currently active Metadata Quality Profile without assigning a replacement profile as active-

-**When** Schema Manager validates platform consistency constraints-

-**Then** deletion is rejected-

-**And** an error is returned with a non-sensitive code and description identifying the consistency issue.-

##### Notes & Design Considerations

**Soft Delete Requirement:**

A soft delete pattern (logical deletion rather than physical removal) is essential for this feature. Instead of physically removing profiles from the database, deleted profiles are marked with a "revoked" status. This preserves historical artifacts that are referenced by past quality assessments, audit logs, and schema publication history, while preventing the deleted profile from being newly assigned or activated on schemas. Hard deletion would break referential integrity and destroy valuable audit trails. Importantly, revoked profiles remain readable for update operations, allowing governance authorities to reference historical profile configurations during data migration and remediation tasks. The profile would be marked as revoked/archived but retained for audit, compliance, forensic purposes, and operational recovery workflows.

**Scoring Behavior for Revoked Profiles:**

Upon revocation, newly published resources will not have quality scores calculated against the revoked profile, effectively removing it from the active quality assessment pipeline. However, bulk update jobs that were already scheduled or queued before the profile was revoked must be allowed to complete and finish recalculating scores. This ensures transactional consistency and prevents data corruption from interrupted bulk operations. The system must track the scheduling timestamp of bulk update jobs to distinguish pre-revocation jobs (which execute to completion) from post-revocation jobs (which are rejected or skipped for the revoked profile).

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24118 - The Governance Authority deletes a selected metadata quality governance rule via the UI and API](../README.md) (Epic)

