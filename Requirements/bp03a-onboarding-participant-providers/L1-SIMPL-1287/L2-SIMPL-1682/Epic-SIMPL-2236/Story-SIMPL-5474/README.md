<!--
key: SIMPL-5474
type: Story
summary: "[API] Applicant dataspace participant creates a public/private keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2236]
created: 2024-10-01
updated: 2026-12-01
-->

# SIMPL-5474 - [API] Applicant dataspace participant creates a public/private keypair

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2236](../README.md) (Epic) › SIMPL-5474 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an onboarded participant with the *Tier 2 setup administration role (ONBOARDER_M)* role

**I want to**

via an API, create a public/private keypair for the participant's agent I'm in charge of completing the onboarding

**So that**

the public/private keypair is stored in my participant agent and I can use it to create the credential creation request and for the secure communication between agents

**Acceptance Criteria:**

1. **Given that the user is logged in with the ONBOARDER_M role, and the API endpoint for keypair generation is available locally on the participant's agent, when the user sends a POST request to /keypair/generate, then the response status code is 204 No Content.**
2. **Given that the API for keypair generation is locally exposed in the participant's agent environment, when the user sends a request from within the local environment, then the request is successfully processed, and the keypair is stored locally within the participant agent.**
3. **Given that the user is logged in with the ONBOARDER_M role, when they attempt to send a request to /keypair/generate, the public/private keypair algorithm is selected from the configuration provided during the setup phase.**
4. **Given that the user is logged in without the ONBOARDER_M role, when they attempt to send a request to /keypair/generate, then the response status code is 403 Unauthorized.**
5. **Given that the public/private keypair is successfully generated, storing it in a keystore, the private key is stored locally in the participant agent.**
6. **If the participant's agent already has a public/private keypair stored, the newer keypair will overwrite the existing one upon successful import.**
7. **If the participant is already onboarded with a credential installed, creating a new keypair will result in the removal of the existing credential, and the participant will no longer be considered part of the dataspace.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2236 - Approved applicant participant - create private/public keypair - API](../README.md) (Epic)

