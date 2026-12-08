<!--
key: SIMPL-2186
type: Epic
summary: Onboarding review initialization
status: Internal QA check
priority: Low
epic_name: Onboarding review initialization
requirement_type: [Functional]
release: [Minor Release Q3-2024]
parents: [SIMPL-1673]
children: [SIMPL-261]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2186 - Onboarding review initialization

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1291](../../README.md) (L1) › [SIMPL-1673](../README.md) (L2) › SIMPL-2186 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Onboarding review initialization**

<!-- field: description -->
## Description

**As an**

applicant dataspace participant,

**I want**

through a UI, submit the request to join the data space,

**so that**

the dataspace governance authority can start the review process.

**Acceptance Criteria**

- **Given that I am an applicant dataspace participant, when I complete and submit the onboarding request form through the UI, then my request is recorded, and the review process by the Dataspace Governance Authority is initiated.**
- **Given that I am a user in the Dataspace Governance Authority with the necessary permissions, when I access the API for onboarding procedure templates, then I can create, update, retrieve, and delete onboarding procedure templates.**
- **Given that I am a user in the Dataspace Governance Authority with the necessary permissions, when I use the MIME types management API, then I can configure and manage the supported MIME types for onboarding-related document submissions.**
- **Given that I am an applicant dataspace participant, when I submit an onboarding request via the API, then my request is recorded, and the review process is initiated.**
- **Given that I am a user in the Dataspace Governance Authority with the necessary permissions, when I access the API for onboarding request management, then I can view, update, approve, or reject onboarding requests.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1673 - Register onboarding application](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-261 - \[UI\] User Responsible for Onboarding Completes the Onboarding Request Form](Story-SIMPL-261/README.md) (Story)

