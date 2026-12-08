<!--
key: SIMPL-21599
type: Story
summary: "[UI] Governance Authority views eIDAS attributes from the uploaded eIDAS document"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19151]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21599 - [UI] Governance Authority views eIDAS attributes from the uploaded eIDAS document

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-19151](../README.md) (Epic) › SIMPL-21599 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role viewing the information page of a specific onboarding request

**I want to**

read the details of the eIDAS document uploaded by an applicant

**So that**

eIDAS identity attributes can be used to review applicants' onboarding requests

**Acceptance Criteria**

1. **GIVEN** that I am logged in as NOTARY\
    **AND** the user has uploaded their eIDAS document as part of the onboarding procedure\
    **WHEN** I open the onboarding request details\
    **AND** see the eIDAS document in the list of documents for the onboarding request\
    **THEN** I can click a "View eIDAS Data" button\
    **AND** I see a pop-up window that shows eIDAS identity attributes shared by the applicant upon eIDAS login

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19151 - Onboarding organizations via eIDAS](../README.md) (Epic)

