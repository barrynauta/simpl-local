<!--
key: SIMPL-20636
type: Story
summary: "[API] Applicant logged in with eIDAS retrieves application info to prefill onboarding creation form"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2025-11-12
updated: 2026-12-01
-->

# SIMPL-20636 - [API] Applicant logged in with eIDAS retrieves application info to prefill onboarding creation form

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-20636 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story explains how eIDAS attributes are mapped to the attributes that are requested for onboarding request creation. Note that according the eIDAS standard, only first name, last name and legal entity name are mandatory.*

| Login Type | First Name | Last Name | Email Address | Organization Name |
| --- | --- | --- | --- | --- |
| Natural Person | eIDAS First Name | eIDAS Family Name | eIDAS email address | N/A |
| Legal Person | eIDAS FIrst Name of the Representative, if any | eIDAS Last Name of the Representative, if any | eIDAS legal email address or representative email address | eIDAS Legal Entity Name |

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), willing to create a new onboarding request after an eIDAS login

**I want to**

via API, retrieve the information used during eIDAS login to fill my onboarding request creation

**So that**

I can complete my onboarding request more quickly and accurately with pre-populated information

**Acceptance Criteria**

1. **GIVEN** that I am an applicant user logged in using eIDAS as a Natural Person\
    **WHEN** I GET /v1/user/onboardingData\
    **THEN** the body contains both my first name and last name
2. **GIVEN** that I am an applicant user logged in using eIDAS as a Natural Person\
    **AND** I have acknowledged sharing my email address during eIDAS login\
    **WHEN** I GET /v1/user/onboardingData\
    **THEN** the body contains my email address
3. **GIVEN** that I am an applicant user logged in using eIDAS as a Legal Person\
    **WHEN** I GET /v1/user/onboardingData\
    **THEN** the body response contains my organisation name mapped from the "Legal Name" eIDAS attribute
4. **GIVEN** that I am an applicant user logged in using eIDAS as a Legal Person\
    **AND** I have acknowledged to share my legal email address during eIDAS login\
    **WHEN** I GET /v1/user/onboardingData\
    **THEN** the body response contains my Legal Email Address
5. **GIVEN** that I am an applicant user logged in using eIDAS as a Legal Person\
    **AND** I have acknowledged to share the representation information\
    **AND** the representative is a natural person\
    **WHEN** I GET /v1/user/onboardingData\
    **THEN** the body response contains the first name and last name of the natural person representative
6. **GIVEN** that I am an applicant user logged in using eIDAS as a Legal Person\
    **AND** the user has not acknowledged sharing their legal email address during eIDAS login\
    **AND** the user has acknowledged to share the representation information\
    **AND** the representative information contains an email address\
    **WHEN** I GET /v1/user/onboardingData\
    **THEN** the body response contains the email address of the representative

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

