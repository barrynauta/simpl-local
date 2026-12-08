<!--
key: SIMPL-5589
type: Story
summary: "[API] Dataspace Governance Authority - renew the participant credential"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-10592]
created: 2024-10-02
updated: 2026-12-01
-->

# SIMPL-5589 - [API] Dataspace Governance Authority - renew the participant credential

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-5589 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager (IATTR_M)* role in the Dataspace Governance Authority

**I want to**

via an API, renew a participant's credential

**So that**

I permit the participants to continue to be in the dataspace

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role and the API endpoint for renewing a participant's credential is available, when the user sends a POST request to renew a credential (/credential/renew) with the required participant identifier, then the API returns the renewed credential in PEM format and the response status code is 200 OK.**
2. **Given that the user is logged in with the IATTR_M role, when the user sends a POST request to renew a credential, the request must include the participant identifier (the unique identifier for the participant whose credential is being renewed). If the value is not provided then the API returns a response status code of 400 Bad Request.**
3. **Given that the user is logged in with the IATTR_M role, when the user sends a POST request to renew a credential (/credential/renew) with a valid participant identifier but the participant does not have created any credentials (no Certificate Signing Request was submitted), then the API returns a response status code of 404 Not Found.**
4. **Given that the user is logged in with the IATTR_M role and the credentials request has already been done for the participant, when the user sends a request to renew the credential, then the API uses the stored Certificate Signing Request provided during the first credentials creation after the approval of the onboarding request.**
5. **Given that the user is logged in with the IATTR_M role but no credentials request is done for the participant, when the user sends a POST request to renew a credential (/credential/renew), then the API returns a response status code of 404 Not Found.**
6. **Given that the user is logged in without the IATTR_M role, when the user attempts to send a POST request to /credential/renew, then the API returns a response status code of 401 Unauthorized, indicating that the user does not have the necessary permissions to perform the operation.**\

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

