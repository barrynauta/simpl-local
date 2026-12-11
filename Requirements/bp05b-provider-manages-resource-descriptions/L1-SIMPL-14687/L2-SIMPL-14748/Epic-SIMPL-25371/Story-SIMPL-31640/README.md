<!--
key: SIMPL-31640
type: Story
summary: "[API] The Governance Authority provides feedback to a Provider about policy syntax validation errors"
status: PBI INTERNAL QA
priority: Low
components: [Data Space Connector, EDC Connector]
parents: [SIMPL-25371]
created: 2026-08-13
updated: 2026-12-04
-->

# SIMPL-31640 - [API] The Governance Authority provides feedback to a Provider about policy syntax validation errors

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14687](../../../README.md) (L1) › [SIMPL-14748](../../README.md) (L2) › [SIMPL-25371](../README.md) (Epic) › SIMPL-31640 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

### Storycard

As Governance Authority, I want the completed-policy validation API to identify invalid access and usage policies and explain why they fail, so that Providers can correct them before publication.

### Acceptance criteria

#### AC1. All supplied policies are valid

| | |
| --- | --- |
| Given | an authorised caller provides a valid completed access policy, usage policy, or both |
| When | the caller requests completed-policy validation |
| Then | the API returns HTTP 200 with `valid: true` |

#### AC2. A readable policy contains an invalid rule

| | |
| --- | --- |
| Given | an authorised caller supplies a completed policy with an unsupported action, an invalid condition, or a missing required value |
| When | the caller requests completed-policy validation |
| Then | the API returns HTTP 400 with an issue identifying the affected policy and the reason it failed |
| And | the issue points to the location within the policy when available |

#### AC3. Access and usage policies both contain errors

| | |
| --- | --- |
| Given | an authorised caller supplies an access policy and a usage policy that both contain errors |
| When | the caller requests completed-policy validation in one request |
| Then | the API returns HTTP 400 with at least one issue for each invalid policy in the same response |

#### AC4. A policy cannot be read as a completed object

| | |
| --- | --- |
| Given | an authorised caller sends a policy value in a format the API cannot read as a completed policy object |
| When | the caller requests completed-policy validation |
| Then | the API returns HTTP 400 |
| And | if the request identifies the affected policy, the issue points to the whole policy and explains the problem |

#### AC5. Retained policies are validated

| | |
| --- | --- |
| Given | the request includes a completed policy retained from a previous resource-description version |
| When | the caller requests completed-policy validation |
| Then | the API checks the retained policy alongside any new or edited policy in the request, even when the original authoring template is unavailable |

To run these checks before submitting a resource description directly through the API, the client calls `POST /policies/validate` with its final policies, including any retained policy, before calling the publication API.

#### AC6. The caller lacks permission to validate policies

| | |
| --- | --- |
| Given | a caller is authenticated but lacks the required Provider permission |
| When | the caller requests completed-policy validation |
| Then | the gateway returns HTTP 403 |

#### AC7. An internal error prevents validation

| | |
| --- | --- |
| Given | an authorised caller requests completed-policy validation |
| When | an internal error prevents the API from completing the checks |
| Then | the API returns HTTP 500 |

### Technical details

Policy Manager's `POST /policies/validate` accepts the completed ODRL JSON-LD objects as `accessPolicy`, `usagePolicy`, or both in one request. The endpoint applies the completed-policy checks used by template materialization and can validate policies independently of the template catalogue. The resource-description UI calls the endpoint with the current policies before the Provider proceeds from the policy step.

HTTP 400 reports a malformed request or a policy validation failure. For policy validation failures, the `application/problem+json` response includes at least one entry in `issues` per invalid policy. The `name` field is a JSON Pointer rooted at `/accessPolicy` or `/usagePolicy` and includes a location within the policy when available. The `detail` field explains the failure. SIMPL-31639 defines the API contract.

Validation uses the reviewed R08 vocabulary and structures, including the Simpl profile namespace `https://ec.europa.eu/simpl/profile`. Access and usage identify the purpose of a policy. Either can use any rule type that the supported profile allows. A resource description still goes through the remaining publication checks after policy validation succeeds. Non-policy RD feedback remains under SIMPL-21591.

### Additional notes

- Completed-policy validation API definition, SIMPL-31639
- HLF2, assign policies to resource descriptions
- R08 ODRL template technical description

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25371 - The Governance Authority provides feedback to a Provider about syntax validation errors of a policy](../README.md) (Epic)

