<!--
key: SIMPL-10592
type: Epic
summary: "Dataspace Governance Authority - Actions on participant's credentials"
status: In Progress
priority: Low
epic_name: "Dataspace Governance Authority - Actions on participant's credentials"
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [IAA]
parents: [SIMPL-10572]
children: [SIMPL-3998, SIMPL-5589, SIMPL-5590, SIMPL-5593, SIMPL-10516, SIMPL-10530, SIMPL-10533, SIMPL-14422, SIMPL-14440, SIMPL-14442, SIMPL-14574, SIMPL-14576, SIMPL-14582, SIMPL-14968, SIMPL-15670, SIMPL-17736]
created: 2025-02-20
updated: 2026-12-01
-->

# SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials

> **Trace:** [SA03 · SIMPL-10778](../../../README.md) (L0) › [SIMPL-1292](../../README.md) (L1) › [SIMPL-10572](../README.md) (L2) › SIMPL-10592 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Dataspace Governance Authority - Actions on participant's credentials**

<!-- field: description -->
## Description

**As A**

Dataspace Governance Authority

**I want to**

perform revocation, renewal, suspension and reactivation operations on any participant's credentials

**So that**

I can enforce security rules, control access, and manage credential validity according to governance requirements

**Acceptance Criteria:**

1. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I retrieve the details of a participant with an active credential\
    **THEN** I see the option to suspend the credential
2. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I suspend the credential of a participant\
    **THEN** the credential is marked as suspended\
    **AND** the participant can no longer operate in the dataspace with the suspended credential until its re-activation
3. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I retrieve the details of a participant with an active credential\
    **THEN** I see the option to revoke the credential
4. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I revoke the credential of a participant\
    **THEN** the credential is permanently marked as revoked\
    **AND** the participant can no longer operate in the dataspace with the revoked credential
5. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I retrieve the details of a participant with an active credential\
    **THEN** I see the option to renew the credential
6. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I renew the credential of a participant\
    **THEN** a new credential is issued\
    **AND** it replaces the previous one
7. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I retrieve the details of a participant with a suspended credential\
    **THEN** I see the option to reactivate the credential
8. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I reactivate the credential of a participant\
    **THEN** the credential is marked as active\
    **AND** the participant can operate again in the dataspace
9. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I retrieve the details of a participant with a suspended credential\
    **THEN** I see the option to revoke the credential
10. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I revoke the credential of a suspended participant\
    **THEN** the credential is permanently marked as revoked\
    **AND** the participant can no longer operate in the dataspace until the credential’s renewal
11. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I retrieve the details of a participant with a revoked credential\
    **THEN** I see the option to renew the credential
12. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I renew the credential of a revoked participant\
    **THEN** a new credential is issued\
    **AND** the participant is reinstated into the dataspace with the new credential

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10572 - Governance Authority - Credentials actions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-3998 - \[API\] Dataspace Governance Authority - revoking the participant access to dataspace](Story-SIMPL-3998/README.md) (Story)
- 🔗 [SIMPL-5589 - \[API\] Dataspace Governance Authority - renew the participant credential](Story-SIMPL-5589/README.md) (Story)
- 🔗 [SIMPL-5590 - \[UI\] Dataspace Governance Authority - revoking the participant access to dataspace](Story-SIMPL-5590/README.md) (Story)
- 🔗 [SIMPL-5593 - \[UI\] Dataspace Governance Authority - participant detail page - renew the participant credentials](Story-SIMPL-5593/README.md) (Story)
- 🔗 [SIMPL-10516 - \[API\] Dataspace Governance Authority - changing the participant credential status](Story-SIMPL-10516/README.md) (Story)
- 🔗 [SIMPL-10530 - \[UI\] \[IMPROVEMENT\] Governance Authority cannot revoke the Participant's credentials being already revoked](Story-SIMPL-10530/README.md) (Story)
- 🔗 [SIMPL-10533 - \[UI\] Dataspace Governance Authority - participants management page - suspending or reactivating the participant credentials](Story-SIMPL-10533/README.md) (Story)
- 🔗 [SIMPL-14422 - \[API\] Dataspace Governance Authority submits or replace a participant certificate signing request](Story-SIMPL-14422/README.md) (Story)
- 🔗 [SIMPL-14440 - \[API\] Dataspace Governance Authority issues a credential to a participant](Story-SIMPL-14440/README.md) (Story)
- 🔗 [SIMPL-14442 - \[API\] Dataspace Governance Authority updates the status of a credential](Story-SIMPL-14442/README.md) (Story)
- 🔗 [SIMPL-14574 - \[UI\] Dataspace Governance Authority manages CSR for a participant](Story-SIMPL-14574/README.md) (Story)
- 🔗 [SIMPL-14576 - \[UI\] Dataspace Governance Authority views participant credentials](Story-SIMPL-14576/README.md) (Story)
- 🔗 [SIMPL-14582 - \[UI\] Dataspace Governance Authority manages credentials from the table](Story-SIMPL-14582/README.md) (Story)
- 🔗 [SIMPL-14968 - \[API\] Applicant submits or replace a certificate signing request](Story-SIMPL-14968/README.md) (Story)
- 🔗 [SIMPL-15670 - \[API\]\[IMPROVEMENT\] Certificate Signing Request submission forbidden if participant has an active credential](Story-SIMPL-15670/README.md) (Story)
- 🔗 [SIMPL-17736 - \[API\] Applicant requests issuance (and download) of their participant's credential](Story-SIMPL-17736/README.md) (Story)

