<!--
key: SIMPL-5482
type: Story
summary: "[API] Applicant dataspace participant generate a CSR"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2239]
created: 2024-10-01
updated: 2026-12-01
-->

# SIMPL-5482 - [API] Applicant dataspace participant generate a CSR

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2239](../README.md) (Epic) › SIMPL-5482 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an onboarded participant with the *Tier 2 setup administration role* (ONBOARDER_M) role

**I want to**

via an API, generate a Certificate Signing Request (\[REDACTED\])

**So that**

I use it to submit the credentials generation in the dataspace governance authority

**Acceptance Criteria:**

1. **Given that the user is logged in with the ONBOARDER_M role, and the API endpoint for generating a CSR is available locally on the participant's agent, when the user sends a POST request to /csr/generate with the required parameters (Distinguished Name (DN)), the response status code is 201 Created, and the response body contains the CSR in PEM format.**
2. **Given that the user is logged in with the ONBOARDER_M role, when the user sends a request to generate a CSR, the request must include the DN: A JSON object containing the CN (Common Name), O (Organization), OU (Organizational Unit), and C (Country) fields. If any of these parameters are missing, the response status code is 400 Bad Request.**
3. **Given that the user is logged in with the ONBOARDER_M role and the public/private keypair has already been created or imported, when the user sends a request to generate a CSR, the API must use the stored public/private keypair from the participant's agent to create the CSR.**
4. **Given that the API for generating a CSR is locally exposed in the participant's agent environment, when the user sends the request from within the local environment, the CSR is generated and returned in PEM format.**
5. **Given that no public/private keypair has been created or imported in the agent, when the user sends a POST request to /csr/generate, the response status code is 404 Not Found.**
6. **Given that the user is logged in without the ONBOARDER_M role, when they attempt to send a POST request to /csr/generate, the response status code is 401 Unauthorized.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2239 - Approved applicant participant - create credentials creation request - API](../README.md) (Epic)

