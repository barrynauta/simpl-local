<!--
key: SIMPL-4636
type: Story
summary: "[UI] Applicant dataspace participant submits a credentials request for my approved onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-32450]
created: 2024-09-13
updated: 2026-12-01
-->

# SIMPL-4636 - [UI] Applicant dataspace participant submits a credentials request for my approved onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-32450](../README.md) (Epic) › SIMPL-4636 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves how onboarding request approval works: credentials will be created from an applicant's public key provided after approval. Related to SIMPL-264*

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the approved onboarding request summary page

**I want to**

select a valid CSR (\[https://datatracker.ietf.org/doc/html/rfc5967)\] previously generated and submit it

**So that**

the CSR is used to generate the credentials to join the dataspace

**Acceptance Criteria:**

1. **Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant, when I navigate to the approved onboarding request summary page, I should see a field to upload or input a valid CSR (Certificate Signing Request) in accordance with RFC 5967.**
2. **Given that I am uploading or inputting a CSR, when I submit the CSR, the system should validate the CSR against the RFC 5967 standard.**
3. **Given that I have uploaded or inputted a valid CSR, when I submit the CSR, the system should use the CSR to generate the credentials to join the dataspace.**
4. **Given that I upload or input an invalid CSR (e.g., malformed, incomplete, or non-compliant with RFC 5967), when I submit the CSR, the system should display an error message indicating that the CSR is invalid and prevent the generation of credentials.**
5. **Given that I upload or input a valid CSR, when the system validates it, I should see a confirmation message indicating that the CSR has been successfully validated.**\*\*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32450 - Approved participant applicant submits credentials creation request](../README.md) (Epic)

