<!--
key: SIMPL-3996
type: Story
summary: "[API] Governance Authority retrieves credential validity status of a participant"
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-11873]
created: 2024-08-27
updated: 2026-12-01
-->

# SIMPL-3996 - [API] Governance Authority retrieves credential validity status of a participant

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-3996 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* role in the Dataspace Governance Authority

**I want to**

via an API, get information about the validity of the credential of a participant

**So that**

I can verify the credential of the participant

**Acceptance Criteria**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, and the API endpoint for retrieving the credential validity of a participant is available, when the user sends a GET request to the API endpoint with the required participant Identifier parameter and the participant has a valid credential, then the response status code is 200 OK, and the response body contains the expiry date of the credential.**
2. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user sends a GET request to the API endpoint with the required participant Identifier parameter and the participant hasn't a valid credential, then the response status code is 404 NOT FOUND.**
3. **Given that the user is logged in without the IATTR_M role in the Dataspace Governance Authority, when the user sends the request to the API endpoint, the API should return an error with status code 403 (Forbidden) indicating that the user does not have the necessary permissions to perform the action.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

