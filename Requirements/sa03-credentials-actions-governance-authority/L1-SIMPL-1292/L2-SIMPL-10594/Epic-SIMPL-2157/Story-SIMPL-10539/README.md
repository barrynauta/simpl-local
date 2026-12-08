<!--
key: SIMPL-10539
type: Story
summary: "[API] Dataspace participant verify credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-02-19
updated: 2026-12-01
-->

# SIMPL-10539 - [API] Dataspace participant verify credentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-10539 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an onboarded participant with the *Tier 2 setup administration role* (ONBOARDER_M) role

**I want to**

via an API, know the status of my credentials installed in the agent, if any

**So that**

I know if the credentials are installed, if they are revoked or suspended and when they will expire

**Acceptance Criteria:**

1. **Given that the user is a dataspace participant with the ONBOARDER_M role and the API endpoint for retrieving the credential status is available, when the user sends a `GET` request to the API endpoint, and the participant has a valid credential, then the API returns a 200 OK response with a response body containing:**
    - **status: `"Valid"`**
    - **expiryDate: the expiration date of the credential**
    - **publicKey: the public key of the credential**
2. **Given that the user is a dataspace participant with the ONBOARDER_M role, when the user sends a `GET` request to the API endpoint, and the participant's credential has expired, then the API returns a 200 OK response with a response body containing:**
    - **status: `"Expired"`**
    - **expiryDate: the expiration date of the credential**
    - **publicKey: the public key of the credential**
3. **Given that the user is a dataspace participant with the ONBOARDER_M role, when the user sends a `GET` request to the API endpoint, and the participant's credential has been revoked, then the API returns a 200 OK response with a response body containing:**
    - **status: `"Revoked"`**
    - **expiryDate: the expiration date of the credential (if available)**
    - **publicKey: the public key of the credential**
4. **Given that the user is a dataspace participant with the ONBOARDER_M role, when the user sends a `GET` request to the API endpoint, and the participant's credential is temporarily suspended, then the API returns a 200 OK response with a response body containing:**
    - **status: `"Suspended"`**
    - **expiryDate: the expiration date of the credential**
    - **publicKey: the public key of the credential**
5. **Given that the user is a dataspace participant with the ONBOARDER_M role, when the user sends a `GET` request to the API endpoint, and no credentials are installed in the agent, then the API returns a 404 NOT FOUND response.**
6. **Given that the user is not authenticated or does not have the ONBOARDER_M role, when they send a `GET` request to the API endpoint, then the API returns a 401 Unauthorized response, indicating insufficient permissions.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

