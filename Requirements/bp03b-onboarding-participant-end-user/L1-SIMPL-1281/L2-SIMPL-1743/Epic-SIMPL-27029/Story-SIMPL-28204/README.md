<!--
key: SIMPL-28204
type: Story
summary: "[SSI TIER 1] End-User logs in using Verifiable Credentials"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27029]
created: 2026-05-28
updated: 2026-12-01
-->

# SIMPL-28204 - [SSI TIER 1] End-User logs in using Verifiable Credentials

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1281](../../../README.md) (L1) › [SIMPL-1743](../../README.md) (L2) › [SIMPL-27029](../README.md) (Epic) › SIMPL-28204 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This User Story focuses on the integration of Keycloak with the SSI Verifier Service.*

More regarding the SSI Verifier Service in the R52.01 SSI Tier 1 - Technical Description

---

**As an**

participant user, wanting to authenticate to a Simpl-Open agent as Simpl End-User or Applicant

**I want to**

log in using my Verifiable Credential accepted by the SSI Verifier Service

**So that**

I can securely access the Simpl-Open agent using a Verifiable Credential in my possession without creating additional accounts

**Acceptance Criteria**

1. **GIVEN** that I am a participant user wanting to authenticate to a Simpl-Open agent\
    **AND** that the Keycloak SSI Verifier Service plugin has been configured (SIMPL-28197)\
    **WHEN** I open a page that requires authentication\
    **THEN** I am redirected to the Keycloak login page\
    **AND** I see a "Verifiable Credential" button
2. **GIVEN** that the Keycloak SSI Verifier Service plugin is configured\
    **AND** Accepted Verifiable Credential Configuration (SIMPL-28197) contains more than one element\
    **WHEN** I click on the "Verifiable Credential" button\
    **THEN** I am presented with a list of accepted Verifiable Credential types
3. **GIVEN** that I can select an accepted Verifiable Credential type\
    **WHEN** I select an accepted Verifiable Credential type\
    **THEN** I am shown a QR code and a URL to initiate the authentication flow with my credential wallet (details in SIMPL-29302)
4. **GIVEN** that the Keycloak SSI Verifier Service plugin is configured\
    **AND** Accepted Verifiable Credential Configuration (SIMPL-28197) contains one element\
    **WHEN** I click on the "Verifiable Credential" button\
    **THEN** I am shown a QR code and a URL to initiate the authentication flow with my credential wallet (details in SIMPL-29302)
5. **GIVEN** that I use a credential wallet to present my Verifiable Credential\
    **WHEN** I scan the QR code or open the URL with my wallet \
    **AND** the wallet presents an invalid Verifiable Credential to the SSI Verifier Service\
    **AND** the SSI Verifier Service fails to validate the presentation\
    **THEN** I am shown an error message.
6. **GIVEN** that I use a credential wallet to present my Verifiable Credential\
    **WHEN** I scan the QR code or open the URL with my wallet \
    **AND** the wallet presents a valid Verifiable Credential to the SSI Verifier Service\
    **AND** the SSI Verifier Service  has successfully validated the presentation\
    **THEN** I am redirected to the original page as an authenticated user

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27029 - Enable Tier1 authentication using Verifiable Credentials](../README.md) (Epic)

