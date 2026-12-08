<!--
key: SIMPL-5475
type: Story
summary: "[API] Applicant dataspace participant imports a public/private keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2237]
created: 2024-10-01
updated: 2026-12-01
-->

# SIMPL-5475 - [API] Applicant dataspace participant imports a public/private keypair

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2237](../README.md) (Epic) › SIMPL-5475 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an onboarded participant with the *Tier 2 setup administration role* (ONBOARDER_M) role

**I want to**

via an API, import a public/private keypair for the participant's agent I'm in charge of completing the onboarding

**So that**

the public/private keypair is stored in my participant agent and I can use it to create the credential creation request and for the secure communication between agents

**Acceptance Criteria:**

1. **Given that the user is logged in with the ONBOARDER_M role, and the API endpoint for keypair import is available locally on the participant's agent, when the user sends a POST request to /keypair/import with the public/private keypair in PEM format in the request body, then the response status code is 200 OK, and the public/private keypair is successfully stored in the participant agent.**
2. **Given that the user is logged in with the ONBOARDER_M role, when the user sends a request to import the public/private keypair, the request body must include both the public and private keys in PEM-encoded format. If the keys are not in the correct format, the response status code is 400 Bad Request.**
3. **Given that the user is logged in with the ONBOARDER_M role, when the user sends a request to import the public/private keypair, the request body must include both the public and private keys in PEM-encoded format. If the keypair algorithm is not matching the one selected by the Dataspace Governance Authority, the response status code is 400 Bad Request.**
4. **Given that the user is logged in without the ONBOARDER_M role, when the user attempts to send a request to /keypair/import, the response status code is 401 Unauthorized.**
5. **Given that the user is logged in with the ONBOARDER_M role, when the user sends a POST request to /keypair/import, the request body must include two properties: publicKey and privateKey, both base64-encoded. If either key is not base64-encoded, the response status code is 400 Bad Request.**
6. **If the participant's agent already has a public/private keypair stored, the newer keypair will overwrite the existing one upon successful import.**
7. **If the participant is already onboarded with a credential installed, importing a new keypair will result in the removal of the existing credential, and the participant will no longer be considered part of the dataspace.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2237 - Approved applicant participant - store already created private/public keypair - API](../README.md) (Epic)

