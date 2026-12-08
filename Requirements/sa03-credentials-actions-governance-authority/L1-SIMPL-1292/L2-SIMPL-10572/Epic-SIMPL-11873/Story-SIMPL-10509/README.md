<!--
key: SIMPL-10509
type: Story
summary: "[API] [IMPROVEMENT] Governance Authority retrieves credential status"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-02-18
updated: 2026-12-01
-->

# SIMPL-10509 - [API] [IMPROVEMENT] Governance Authority retrieves credential status

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-10509 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves how the APIs regarding credentials information return information about the credential validity. Until this, there wasn't direct information about the status of the credentials. Related to SIMPL-1123.*

**As A**

user with *Tier 2 identity attributes manager (IATTR_M)* role in the Dataspace Governance Authority

**I want to**

via the API for getting the credentials information of a participant, retrieve the status of the credentials

**So that**

I know if the crededentials are active or blocked (by a revoke or a suspension)

**Acceptance Criteria:**

- **Given that the user is logged in with the IATTR_M \_\_ role in the Dataspace Governance Authority, and the API endpoint for retrieving the credential validity of a participant is available, when the user sends a GET request to the API endpoint with the required participant Identifier parameter and the participant has a valid credential, then the response status code is `200 OK`, and the response body contains the expiry date of the credential and a new field `status` with the value `"Valid"`.**
- **Given that the user is logged in with the IATTR_M \_\_ role in the Dataspace Governance Authority, when the user sends a GET request to the API endpoint with the required participant Identifier parameter and the participant has an expired credential, then the response status code is `200 OK`, and the response body contains the expiry date of the credential and the `status` field with the value `"Expired"`.**
- **Given that the user is logged in with the IATTR_M \_\_ role in the Dataspace Governance Authority, when the user sends a GET request to the API endpoint with the required participant Identifier parameter and the participant has a revoked credential, then the response status code is `200 OK`, and the response body contains the expiry date of the credential and the `status` field with the value `"Revoked"`.**
- **Given that the user is logged in with the IATTR_M \_\_ role in the Dataspace Governance Authority, when the user sends a GET request to the API endpoint with the required participant Identifier parameter and the participant has a suspended credential, then the response status code is `200 OK`, and the response body contains the expiry date of the credential and the `status` field with the value `"Suspended"`.**
- **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user sends a GET request to the API endpoint with the required participant identifier and the participant has no credentials issued, then the API returns a 200 OK response with an empty array in the response body, indicating that no credentials are currently associated with the participant.**
- **Given that the user is logged in without the IATTR_M \_\_ role in the Dataspace Governance Authority, when the user sends the request to the API endpoint, then the API should return an error with status code `403 Forbidden `indicating that the user does not have the necessary permissions to perform the action.**

The updated OpenAPI definition can be found here: [adding status credentials (!215) · Merge requests · Simpl / Simpl-Open / Development / IAA / Common · GitLab](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/merge_requests/215/diffs)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

