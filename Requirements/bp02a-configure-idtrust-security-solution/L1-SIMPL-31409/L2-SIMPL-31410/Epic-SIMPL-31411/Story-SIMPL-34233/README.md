<!--
key: SIMPL-34233
type: Story
summary: Applicant accepts changed Terms and Conditions
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31411]
created: 2026-10-02
updated: 2026-12-03
-->

# SIMPL-34233 - Applicant accepts changed Terms and Conditions

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-31409](../../../README.md) (L1) › [SIMPL-31410](../../README.md) (L2) › [SIMPL-31411](../README.md) (Epic) › SIMPL-34233 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

This user story aims to extend Keycloak Terms and condition feature to ensure that applicants accepts terms and conditions when they are changed by administrators. This user story can be tested if the Governance Authority keycloak instance is configured according to the user manual that will be provided (see AC5 and AC6).

---

**As an**

Applicant

**I want to**

review and accept Terms and Conditions again when they have changed

**So that**

I can make an informed decision before accessing the onboarding application

**Acceptance criteria:**

1. **GIVEN** Terms and Conditions have been configured\
    **AND** I am registering for the first time\
    **WHEN** I reach the Terms and Conditions step of registration\
    **THEN** I see the configured Terms and Conditions\
    **AND** I must accept them before I can complete registration.
2. **GIVEN** Terms and Conditions have been configured\
    **AND** I have previously accepted the current Terms and Conditions\
    **WHEN** I log in again and the Terms and Conditions content has not changed\
    **THEN** I do not see the Terms and Conditions screen\
    **AND** I can continue with my login.
3. **GIVEN** Terms and Conditions have been configured\
    **AND** I have previously accepted them\
    **AND** the Terms and Conditions content has changed since my acceptance\
    **WHEN** I next log in\
    **THEN** I see the changed Terms and Conditions\
    **AND** I must accept them before I can continue.
4. **GIVEN** I am shown the Terms and Conditions screen during registration or login\
    **WHEN** I decline the Terms and Conditions\
    **THEN** I do not complete the registration or login flow\
    **AND** I am not recorded as having accepted the Terms and Conditions.

**Technical notes:**

1. The [Tier1 Authentication Documentation](https://code.europa.eu/simpl/simpl-open/security/access-control-and-trust/authentication-provider-federation/authentication-provider/tier-1-authentication-docs) must be updated to outline how to configure Keycloak to manage terms and condition changes
2. The Onboarding Frontend user manual must be updated to link the above documentation as part of the onboarding request and applicant account deletion.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31411 - Governance Authority configures terms and conditions for Applicants](../README.md) (Epic)

