<!--
key: SIMPL-14411
type: Story
summary: "[API] Dataspace Governance Authority agent creates a participant"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-18
updated: 2026-12-01
-->

# SIMPL-14411 - [API] Dataspace Governance Authority agent creates a participant

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14411 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority agent

**I want to**

via an API, create a participant identified by its organization name

**So that**

I can let any user within the Dataspace Governance Authority with appropriate roles operate on them

**Acceptance Criteria:**

1. **GIVEN** the caller is an internal service within the Dataspace Governance Authority agent (not via a Tier 1 gateway)\
    **AND** the request body contains:\
    organizationName (string max 255 length) - the unique organization name\
    applicant (object) - object containing an email field (formatted as a string in email format) of the organization's legal representative who onboarded to the dataspace as APPLICANT to manage the onboarding request\
    **WHEN** it sends a POST /participants request\
    **THEN** the API returns HTTP 201 Created\
    **AND** the response is containing:\
    id (uuid) - unique identifier of the newly created participant,\
    organizationName (string) - the organization represented by the participant,\
    creationTimestamp (timestamp) - timestamp when the participant was registered,\
    updateTimestamp (timestamp) - timestamp when the participant was updated last time
2. **GIVEN** the caller is an internal service within the Dataspace Governance Authority agent (not via a Tier 1 gateway)\
    **WHEN** the caller sends a POST /participants request\
    **AND** the request payload is missing required fields or has invalid values\
    **THEN** the API returns HTTP 400 Bad Request
3. **GIVEN** the caller is an internal service within the Dataspace Governance Authority agent (not via a Tier 1 gateway)\
    **WHEN** the caller sends a POST /participants request\
    **AND** the request payload contains an applicant email equal to another applicant email already in the system\
    **THEN** the API returns HTTP 409 Conflict

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

