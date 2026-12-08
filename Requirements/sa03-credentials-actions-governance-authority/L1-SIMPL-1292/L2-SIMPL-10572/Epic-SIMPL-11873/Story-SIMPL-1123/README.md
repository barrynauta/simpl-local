<!--
key: SIMPL-1123
type: Story
summary: "[API] Governance Authority retrieves onboarded participants"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-11873]
created: 2024-06-26
updated: 2026-12-01
-->

# SIMPL-1123 - [API] Governance Authority retrieves onboarded participants

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-1123 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* role in the Dataspace Governance Authority

**I want to**

via an API, read the information about any onboarded participant

**So that**

I can consult the participants

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, and the API endpoint for reading an onboarded participant is available, when the user sends a GET request to the API endpoint with the required participant Identifier parameter, then the response status code is 200 OK, and the response body contains the requested participant's details, including Participant name, Participant type, Applicant user email, Onboarding date, Public Key and Participant Identifier.**
2. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, and the API endpoint for listing all onboarded participants is available, when the user sends a GET request to the API endpoint, then the response status code is 200 OK, and the response body contains a pagination result of a list of all onboarded participants, including their Participant name, Participant type, Applicant user email, Onboarding date, Public Key and Participant Identifier.**

Note: in the new version of the API (v1) the participant list is obtained via a "GET /participants"

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

