<!--
key: SIMPL-20243
type: Story
summary: "[UI] Applicant uploads and reads eIDAS document on their onboarding procedure"
status: DevTeam PBI is ready for Implementation check
priority: Medium
impact_on: Business
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-19151]
created: 2025-11-03
updated: 2026-12-01
-->

# SIMPL-20243 - [UI] Applicant uploads and reads eIDAS document on their onboarding procedure

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-20243 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), navigating to the onboarding request summary page

**I want to**

via UI, upload and read the details of my eID identity after a successful eIDAS login

**So that**

my eIDAS identity attributes can be used to review my onboarding request

**Acceptance Criteria:**

1. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant\
    **AND** a document template of type eIDAS has been defined for the onboarding procedure template related to my onboarding request (see SIMPL-20519)\
    **WHEN** I open my onboarding request\
    **THEN** I see the eIDAS document input form in the list of onboarding request documents
2. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant\
    **AND** a document template of type eIDAS has been defined for the onboarding procedure template related to my onboarding request\
    **AND** I have logged in to the application via eIDAS using my eID credentials \
    **AND** the onboarding request is in the IN PROGRESS status\
    **WHEN** I open my onboarding request\
    **THEN** I see the eIDAS document input form in the list of onboarding request documents\
    **AND** I see an enabled button "Retrieve My eIDAS Data"
3. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant\
    **AND** a document template of type eIDAS has been defined for the onboarding procedure template related to my onboarding request\
    **AND** I have logged in to the application via eIDAS using my eID credentials \
    **AND** the onboarding request is in the IN PROGRESS status\
    **WHEN** I click on the "Retrieve My eIDAS Data"\
    **THEN** the eID information is fetched in the background\
    **AND** the "View My eIDAS Data" button appears
4. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant\
    **AND** a document of type eIDAS has been defined for the onboarding procedure template related to my onboarding request\
    **AND** I have logged in to the application via eIDAS using my eID credentials \
    **AND** I have uploaded my eID attributes\
    **WHEN** I click on the "View My eIDAS Data" button\
    **THEN** I see a pop-up window that shows the eIDAS identity attributes shared with the service provider during login
5. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant\
    **AND** a document template of type eIDAS has been defined for the onboarding procedure template related to my onboarding request\
    **AND** I have logged in to the application using an authentication method different from eIDAS (invoke the GET /user described in SIMPL-20635)\
    **WHEN** I open my onboarding request\
    **THEN** I see the eIDAS document input form in the list of documents that I can upload\
    **AND** I see a note on the eIDAS document that says that "Only users authenticated via eIDAS can upload this document."
6. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant\
    **AND** a document template of type eIDAS has been defined for the onboarding procedure template related to my onboarding request\
    **AND** I have logged in to the application via eIDAS using my eID credentials \
    **WHEN** I click on the "Retrieve My eIDAS Data"\
    **AND** an unexpected error occurs when invoking the API\
    **THEN** an error message is displayed
7. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant\
    **AND** a document of type eIDAS has been defined for the onboarding procedure template related to my onboarding request\
    **AND** I have logged in to the application via eIDAS using my eID credentials \
    **AND** I have uploaded my eID attributes\
    **WHEN** I click on the "View My eIDAS Data" button\
    **AND** an unexpected error occurs when invoking the API\
    **THEN** an error message is displayed

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

