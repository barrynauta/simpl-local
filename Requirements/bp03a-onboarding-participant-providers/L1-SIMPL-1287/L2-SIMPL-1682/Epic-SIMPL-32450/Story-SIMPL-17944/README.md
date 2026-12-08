<!--
key: SIMPL-17944
type: Story
summary: "[UI][REFACTOR] Applicant dataspace participant submits a credentials request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-32450]
created: 2025-09-08
updated: 2026-12-01
-->

# SIMPL-17944 - [UI][REFACTOR] Applicant dataspace participant submits a credentials request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-32450](../README.md) (Epic) › SIMPL-17944 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story refactors the API endpoint called by the page functionality using the v2 endpoint*

**As a**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the approved onboarding request summary page

**I want to**

select a valid CSR (\[https://datatracker.ietf.org/doc/html/rfc5967\]) previously generated and submit it

**So that**

the CSR is used to generate the credentials to join the dataspace

**Acceptance Criteria:**

1. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user\
    **WHEN** I navigate to the approved onboarding request summary page\
    **THEN** I should see a field to upload or input a valid CSR (Certificate Signing Request) in accordance with RFC 5967
2. **GIVEN** that I am uploading or inputting a CSR\
    **WHEN** I submit the CSR\
    **THEN** the page should invoke the PUT tier1/v2/participants/ {participantId}/csr API with the CSR payload\
    **AND** the system should validate the CSR against the RFC 5967 standard
3. **GIVEN** that I upload or input an invalid CSR (e.g., malformed, incomplete, or non-compliant with RFC 5967)\
    **WHEN** I submit the CSR\
    **THEN** the system should display an error message indicating that the CSR is invalid
4. **GIVEN** that I upload or input a valid CSR\
    **WHEN** the system validates it and the API call to PUT tier1/v2/participants/{participantId}/csr succeeds\
    **THEN** I should see a confirmation message indicating that the CSR has been successfully processed

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32450 - Approved participant applicant submits credentials creation request](../README.md) (Epic)

