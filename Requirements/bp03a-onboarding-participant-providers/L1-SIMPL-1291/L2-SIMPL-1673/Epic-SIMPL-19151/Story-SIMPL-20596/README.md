<!--
key: SIMPL-20596
type: Story
summary: "[API] Governance Authority Users reads eIDAS attributes from the uploaded eIDAS document"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2025-11-12
updated: 2026-12-01
-->

# SIMPL-20596 - [API] Governance Authority Users reads eIDAS attributes from the uploaded eIDAS document

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-20596 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This API allows the Applicant and the Notary to read the eIDAS identity attributes uploaded as eIDAS documents (the upload is described in SIMPL-20249).*

---

**As A**

Governance Authority user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT) or responsible for reviewing the onboarding requests (NOTARY)

**I want to**

via API, read the identity attributes of eIDAS document after their upload

**So that**

I can have an overview of the information shared with the governance authority

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the APPLICANT role\
    **AND** I have uploaded my eIDAS document during my onboarding\
    **WHEN** I call GET /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on the document with type eIDAS\
    **THEN** I receive a 200 OK response\
    **AND** the response contains the list of attribute name and attribute value linked to my identity
2. **GIVEN** that I am logged with the NOTARY role \
    **AND** an applicant has uploaded their eIDAS document during onboarding\
    **WHEN** I call GET /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on the document with type eIDAS\
    **THEN** I receive a 200 OK response\
    **AND** the response contains the list of attribute name and attribute value linked to the applicant identity
3. **GIVEN** that I am logged in with the APPLICANT role\
    **AND** I have not uploaded my eIDAS document during my onboarding\
    **WHEN** I call GET /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on the document with type eIDAS\
    **THEN** I receive a 400 Bad Request response\
    **AND** the response contains the message "eIDAS attributes are available only after the upload of an eIDAS document**`*`**
4. **GIVEN** that I am logged in with the NOTARY role\
    **AND** the applicant hasn't uploaded their eIDAS document during onboarding\
    **WHEN** I call GET /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on the document with type eIDAS\
    **THEN** I receive a 400 Bad Request response\
    **AND** the response contains the message "eIDAS attributes are available only after the upload of an eIDAS document
5. **GIVEN** that I am logged in with the APPLICANT role\
    **WHEN** I call GET /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on a document that is not included in my onboarding request\
    **THEN** I receive a 403 Forbidden response
6. **GIVEN** that I am logged in with the APPLICANT or NOTARY role\
    **WHEN** I call GET /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes on the document type different from eIDAS\
    **AND** the document exists\
    **AND** I have the permission to see it\
    **THEN** I receive a 400 Bad Request response\
    **AND** the response contains the message "eIDAS attributes are available only on documents of type eIDAS"
7. **GIVEN** that I am logged in with a role different from APPLICANT or NOTARY\
    **WHEN** I call GET /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes \
    **THEN** I receive a 403 Forbidden response
8. **GIVEN** that I am not authenticated\
    **WHEN** I call GET /onboardingRequests/{onboardingRequestId}/documents/{documentId}/eidasAttributes \
    **THEN** I receive a 401 Unauthorized response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

