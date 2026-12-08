<!--
key: SIMPL-19151
type: Epic
summary: Onboarding organizations via eIDAS
status: In Progress
priority: Low
epic_name: Onboarding organizations via eIDAS
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
parents: [SIMPL-1673]
children: [SIMPL-20243, SIMPL-20249, SIMPL-20596, SIMPL-20636, SIMPL-21599, SIMPL-21602, SIMPL-21608, SIMPL-22684, SIMPL-22686, SIMPL-22924, SIMPL-23296, SIMPL-23302, SIMPL-23304]
created: 2025-10-06
updated: 2026-12-01
-->

# SIMPL-19151 - Onboarding organizations via eIDAS

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1291](../../README.md) (L1) › [SIMPL-1673](../README.md) (L2) › SIMPL-19151 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Onboarding organizations via eIDAS**

<!-- field: description -->
## Description

*A service provider is an organisation or entity that delivers services to customers or users, typically through a platform, network, or interface. In the context of eIDAS, a service provider is any public or private entity that provides online services and uses electronic identification for authentication. Under eIDAS, service providers must accept electronic identification means (eIDs) from notified schemes in other EU member states that meet the required assurance level for accessing their services. This enables cross-border recognition of digital identities across the EU.*

*In the context of Simpl-Open, organisations that are already eIDAS service providers can integrate or extend  Simpl-Open to enable users to authenticate using their eID credentials.*

---

**As an**

applicant dataspace participant holding a national eID account that enables identification as a legal person, willing to join a dataspace governed by a Service Provider located in an EU Member State participating in the eIDAS network,

**I want**

I want to submit an onboarding request by logging in with my eID

**So that**

eIDAS-relevant data are automatically included in the onboarding request.

**Acceptance criteria:**

1. **GIVEN** I am an applicant dataspace participant with a national eID account that identifies me as a legal person\
    **WHEN** I submit an onboarding request\
    **THEN** my legal representative information and eIDAS-relevant data are automatically included in the request and the request is marked as eIDAS-certified
2. **GIVEN** I am an applicant dataspace participant with a national eID account that identifies me as a representative of a legal person\
    **WHEN** I submit an onboarding request\
    **THEN** the legal representative information and eIDAS-relevant data are automatically included in the request and the request is marked as eIDAS-certified

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1673 - Register onboarding application](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-20243 - \[UI\] Applicant uploads and reads eIDAS document on their onboarding procedure](Story-SIMPL-20243/README.md) (Story)
- 🔗 [SIMPL-20249 - \[API\] Applicant uploads eIDAS document on onboarding procedure template](Story-SIMPL-20249/README.md) (Story)
- 🔗 [SIMPL-20596 - \[API\] Governance Authority Users reads eIDAS attributes from the uploaded eIDAS document](Story-SIMPL-20596/README.md) (Story)
- 🔗 [SIMPL-20636 - \[API\] Applicant logged in with eIDAS retrieves application info to prefill onboarding creation form](Story-SIMPL-20636/README.md) (Story)
- 🔗 [SIMPL-21599 - \[UI\] Governance Authority views eIDAS attributes from the uploaded eIDAS document](Story-SIMPL-21599/README.md) (Story)
- 🔗 [SIMPL-21602 - \[API\] Applicant authenticated with eIDAS creates onboarding request](Story-SIMPL-21602/README.md) (Story)
- 🔗 [SIMPL-21608 - \[UI\] Applicant creates or resumes onboarding process after eIDAS login](Story-SIMPL-21608/README.md) (Story)
- 🔗 [SIMPL-22684 - \[UI\] Applicant creates or resume onboarding process after Keycloak registration](Story-SIMPL-22684/README.md) (Story)
- 🔗 [SIMPL-22686 - \[API\] Applicant registered with Keycloak creates an onboarding request](Story-SIMPL-22686/README.md) (Story)
- 🔗 [SIMPL-22924 - \[API\]\[IMPROVEMENT\] Applicant authenticated with eIDAS creates onboarding request without prefill checks](Story-SIMPL-22924/README.md) (Story)
- 🔗 [SIMPL-23296 - \[API\] Authenticated applicant user retrieves their basic user information](Story-SIMPL-23296/README.md) (Story)
- 🔗 [SIMPL-23302 - \[UI\] Remove applicant user information input fields in the onboarding creation form](Story-SIMPL-23302/README.md) (Story)
- 🔗 [SIMPL-23304 - \[UI\] Deprecate the legacy onboarding request creation page](Story-SIMPL-23304/README.md) (Story)

