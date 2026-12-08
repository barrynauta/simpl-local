<!--
key: SIMPL-20245
type: Story
summary: End-User logs in into eIDAS demo node
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19149]
created: 2025-11-03
updated: 2026-12-01
-->

# SIMPL-20245 - End-User logs in into eIDAS demo node

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-19149](../README.md) (Epic) › SIMPL-20245 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This User Story focuses on the integration of Keycloak with the demo eIDAS node, whose installation has been documented here: \[REDACTED\] . The page also contains some demo users to use to test the login flow. This is the first version of the Login flow. The additional country selection page that should be shown to the user before the actual redirect to the eIDAS node will be covered in SIMPL-20244.*

*Note that natural persons will always share first name, last name and email address. Legal Persons will always share the organization name and either the legal email address or the email address of the representative.*

---

**As an**

participant user, wanting to authenticate to a Simpl-Open agent as Simpl End-User or Applicant

**I want to**

log in using my eID credentials through the eIDAS network

**So that**

I can securely access the dataspace using my trusted national identity credentials without creating additional accounts

**Acceptance Criteria**

1. **GIVEN** that I am a participant user wanting to authenticate to a Simpl-Open agent\
    **AND** that the Keycloak eIDAS plugin has been configured (SIMPL-20254)\
    **WHEN** I open a page that requires authentication\
    **THEN** I am redirected to the Keycloak login page\
    **AND** I see a "Login with eIDAS" button
2. **GIVEN**  that the Keycloak eIDAS plugin is configured\
    **WHEN** I click on the "Login with eIDAS" button\
    **THEN** I want to be redirected to the login flow pages of the Demo eIDAS node (divided in 3 steps, see attachment)
3. **GIVEN** that I am successfully redirected to the Login page (step 3) of the eIDAS demo node\
    **WHEN** I insert a valid credential\
    **THEN** I am redirected to the original page as authenticated user
4. **GIVEN** that I am successfully redirected to the Login page (step 3) of the eIDAS demo node\
    **WHEN** I insert an invalid credential\
    **THEN** I am redirected to a Keycloak error page\
    **AND** the page shows the error returned by the demo eIDAS node ^(1)^
5. **GIVEN** that, as a natural person, I am successfully redirected to the Login page (step 3) of the eIDAS demo node \
    **AND** I do not share my email address in step 2 of the eIDAS demo node login flow\
    **WHEN** I insert a valid credential\
    **THEN** I am redirected to a Keycloak error page\
    **AND** the page shows an error saying "The email address must be provided to continue"
6. **GIVEN** that, as a legal person, I am successfully redirected to the Login page (step 3) of the eIDAS demo node\
    **AND** I do not share my legal email address, or representative email address, in step 2 of the eIDAS demo node login flow\
    **WHEN** I insert a valid credential\
    **THEN** I am redirected to a Keycloak error page\
    **AND** the page shows an error saying "The email address must be provided to continue"

^(1) The demo eIDAS node does not show any login error message, it simply redirects the user back to the Service Provider by providing error details in form of a JSON.^

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19149 - Federate Simpl Tier1 Identity Provider with eIDAS eID](../README.md) (Epic)

