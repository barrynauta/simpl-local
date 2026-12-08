<!--
key: SIMPL-10085
type: Story
summary: "[API] Disable/Enable user for accessing agent APIs"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19579]
created: 2025-01-29
updated: 2026-12-01
-->

# SIMPL-10085 - [API] Disable/Enable user for accessing agent APIs

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-10085 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* (T1UAR_M) role

**I want to**

via an API, disable/enable the Tier 1 user

**So that**

I can ensure that the user is unable/able to access the agent functionalities

**Acceptance Criteria**

- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for disabling a Tier 1 user is available when the user sends a PUT request to /user/{id}/disable with the required parameters, then the response status code is 204 OK, and the response body confirms that the user has been successfully disabled.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for disabling a Tier 1 user is available when the user sends a PUT request to /user/{id}/disable with a non-existent user ID, then the response status code is 404 Not Found, and the response body contains an appropriate error message.**
- **Given that the user is logged in without the T1UAR_M role, and the API endpoint for disabling a Tier 1 user is available when the user sends a PUT request to /user/{id}/disable, then the response status code is 401 Unauthorized, and the response body contains an appropriate error message.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for disabling a Tier 1 user is available when the user sends a PUT request to /user/{id}/enable with the required parameters, then the response status code is 204 OK, and the response body confirms that the user has been successfully enabled.**
- **Given that the user is logged in with the T1UAR_M role, and the API endpoint for disabling a Tier 1 user is available when the user sends a PUT request to /user/{id}/enable with a non-existent user ID, then the response status code is 404 Not Found, and the response body contains an appropriate error message.**
- **Given that the user is logged in without the T1UAR_M role, and the API endpoint for disabling a Tier 1 user is available when the user sends a PUT request to /user/{id}/enable, then the response status code is 401 Unauthorized, and the response body contains an appropriate error message.**
- **Given that the user is not logged in, and the API endpoint for disabling/enabling a Tier 1 user is available, when the user sends a PUT request to /user/{id}/disable, then the response status code is 401 Unauthorized, and the response body contains an appropriate error message.**
- **Given that a user has been disabled when the user tries to login to the system then the login is rejected and the user sees a message that says "Account is disabled, contact your administrator."**

The updated OpenAPI definition can be found here: \[https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/compare/develop...feature%2Fstory-enable-disable-user?view=inline#983270e2ef8f196d73eff652aebf383be2d43f47\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

