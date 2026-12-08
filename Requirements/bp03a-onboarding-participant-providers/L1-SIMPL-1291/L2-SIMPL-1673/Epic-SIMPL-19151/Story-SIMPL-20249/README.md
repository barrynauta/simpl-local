<!--
key: SIMPL-20249
type: Story
summary: "[API] Applicant uploads eIDAS document on onboarding procedure template"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2025-11-03
updated: 2026-12-01
-->

# SIMPL-20249 - [API] Applicant uploads eIDAS document on onboarding procedure template

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-20249 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT)

**I want to**

upload my eID identity after a successful eIDAS login

**So that**

my eIDAS identity attributes can be used to review my onboarding request

**Acceptance Criteria**

1. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding (APPLICANT)\
    **AND** I logged in using my eIDAS credentials\
    **AND** a document template of type eIDAS is linked to the onboarding template of my onboarding request\
    **WHEN** I try uploading my eID identity document, calling POST /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on the document with type eIDAS\
    **THEN** I received a 204 No Content response\
    **AND** the eIDAS document is fetched from the Tier1 authentication provider\
    **AND** the eIDAS document raw content is stored in the onboarding request data
2. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding (APPLICANT)\
    **AND** I haven't logged in using eIDAS \
    **AND** a document template of type eIDAS is linked to the onboarding template of my onboarding request\
    **WHEN** I try uploading my eID identity document, calling POST /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on the document with type eIDAS\
    **THEN** I received a 409 Conflict error\
    **AND** the title of the error is "Only users authenticated via eIDAS can upload this document"
3. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding (APPLICANT)\
    **WHEN** I try uploading my eID identity document, calling POST /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on a document with type different from eIDAS\
    **THEN** I receive a 400 Bad Request\
    **AND** the title of the error is "This operation is allowed only on a document of type eIDAS"
4. **GIVEN** that I am authenticated without the APPLICANT role\
    **WHEN** I try uploading my eID identity document, calling POST /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on a document with type different from eIDAS\
    **THEN** I receive a 403 Forbidden Error
5. **GIVEN** that I am not authenticated\
    **WHEN** I try uploading my eID identity document, calling POST /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on a document with type different from eIDAS\
    **THEN** I receive a 401 Unauthorized Error

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

