<!--
key: SIMPL-18524
type: Story
summary: "Using identity attributes in the API to provide a list of a provider's own resource descriptions"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-12899]
created: 2025-09-18
updated: 2026-12-01
-->

# SIMPL-18524 - Using identity attributes in the API to provide a list of a provider's own resource descriptions

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-12897](../../../README.md) (L1) › [SIMPL-12898](../../README.md) (L2) › [SIMPL-12899](../README.md) (Epic) › SIMPL-18524 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to verify if a request to retrieve the list of own resource descriptions by a provider is authorised, based on the included identity attributes |
| so that |  I can ensure that I provide the information only to authorised providers |

### Acceptance criteria

The tier 2 identity attributes authorising the management of Resource descriptions are:

- DATA_PROVIDER_PUBLISHER
- APP_PROVIDER_PUBLISHER
- INFRA_PROVIDER_PUBLISHER

| | |
| --- | --- |
| When | I, the Governance Authority, receive a request from a Provider to retrieve a list of their own Resource descriptions |
| then | I, the Governance Authority, check the authentication |
| and | I, the Governance Authority, check that  the identity attributes authorise the management of Resource descriptions. |

### Additional notes

For more explanations regarding tier 2 identification, authentication and authorisation see \[REDACTED\].

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12899 - A Provider consults an overview of its Resource descriptions via UI and API](../README.md) (Epic)

