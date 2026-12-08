<!--
key: SIMPL-10516
type: Story
summary: "[API] Dataspace Governance Authority - changing the participant credential status"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10592]
created: 2025-02-18
updated: 2026-12-01
-->

# SIMPL-10516 - [API] Dataspace Governance Authority - changing the participant credential status

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-10516 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager (IATTR_M)* role in the Dataspace Governance Authority

**I want to**

via an API change the status of a credential for a given participant

**So that**

I can revoke, suspend or enable again the credential for the given participant, blocking, (temporarily or definitely) or enabling the interactions of that participant in dataspace

**Acceptance Criteria:**

1. **Given** that the user is logged in with the IATTR_M role in the Dataspace Governance Authority **and** the API endpoint for modifying the credential status of a participant is available, **When** the user sends a `PATCH` request to the API endpoint with the required participant Identifier parameter **and** a valid `status` value (`Revoked`, `Suspended`, or `Valid`) in the request body, **Then** the response status code is `200 OK`, **and** the credential status is updated accordingly.
2. **Given** that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, **When** the user sends a `PATCH` request to the API endpoint with the required participant Identifier parameter **and** the `status` value set to `Revoked`, **Then** the response status code is `200 OK`, the credential is permanently revoked **and** the response body contains the updated credential status.
3. **Given** that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, **When** the user sends a `PATCH` request to the API endpoint with the required participant Identifier parameter **and** the `status` value set to `Suspended`, **Then** the response status code is `200 OK`, the credential is temporarily suspended **and** the response body contains the updated credential status.
4. **Given** that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, **When** the user sends a `PATCH` request to the API endpoint with the required participant Identifier parameter **and** the `status` value set to `Valid`, **Then** the response status code is `200 OK`, the credential is reactivated **and** the response body contains the updated credential status.
5. **Given** that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, **When** the user sends a `PATCH` request to the API endpoint with the required participant Identifier parameter **and** the `status` value set to `Expired`, **Then** the response status code is `400 BAD REQUEST` because an expired credential cannot be reactivated.
6. **Given** that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, **When** the user sends a `PATCH` request to the API endpoint with the required participant Identifier parameter **and** an invalid `status` value, **Then** the response status code is `400 BAD REQUEST` **and** an error message is returned indicating that the status is invalid.
7. **Given** that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, **When** the user sends a `PATCH` request to the API endpoint with a participant Identifier that does not exist, **Then** the response status code is `404 NOT FOUND` **and** an error message is returned.
8. **Given** that the user is logged in without the IATTR_M role in the Dataspace Governance Authority, **When** the user sends a request to the API endpoint, **Then** the API should return an error with status code `401 UNAUTHORIZED` indicating that the user does not have the necessary permissions to perform the action.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

