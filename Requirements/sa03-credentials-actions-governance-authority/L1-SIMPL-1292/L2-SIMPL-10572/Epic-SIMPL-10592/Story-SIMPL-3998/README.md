<!--
key: SIMPL-3998
type: Story
summary: "[API] Dataspace Governance Authority - revoking the participant access to dataspace"
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-10592]
created: 2024-08-27
updated: 2026-12-01
-->

# SIMPL-3998 - [API] Dataspace Governance Authority - revoking the participant access to dataspace

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-3998 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* role in the Dataspace Governance Authority

**I want to**

via an API, revoke a participant's credential

**So that**

I can block all the interactions for that participant in dataspace

**Acceptance Criteria**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, and the API endpoint for revoking the credential of a participant is available, when the user sends a DELETE request to the API endpoint with the required participant Identifier parameter and the participant has a valid credential, then the participant's credentials are deleted and a response status code is 200 OK.**
2. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user sends a DELETE request to the API endpoint with the required participant Identifier parameter and the participant and the credential is not found, then the response status code is 404 NOT FOUND.**
3. **Given that the user is logged in without the IATTR_M role in the Dataspace Governance Authority, when the user sends the request to the API endpoint, the API should return an error with status code 401 (Unauthorized) indicating that the user does not have the necessary permissions to perform the action.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

