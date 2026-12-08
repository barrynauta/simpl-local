<!--
key: SIMPL-493
type: Story
summary: UI for defining access policies
status: DevTeam PBI is ready for Implementation check
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-936]
created: 2024-05-28
updated: 2026-12-01
-->

# SIMPL-493 - UI for defining access policies

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14733](../../README.md) (L2) › [SIMPL-936](../README.md) (Epic) › SIMPL-493 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a Provider User

I want use an UI to support the formulation of the access policies in a machine-readable format

So that I can define the access policies to my dataset/application/infrastructure, i.e. define the condition that a consumer can access these resources.

---

**Technical Detail**

Editor to set the parameters for the minimal access policy defined in \[REDACTED\]

!\[REDACTED\]|width=502,height=414!!\[REDACTED\]|width=681!

The UI should allow to write one or multiple access policies. For each Policy it is possible to set 4 parameters

- action: Can be either be search, consume, restrictedConsume
- attribute: select one of the available security attributes. The list of attributes are from an API of Aruba (\[REDACTED\] /identity-attribute/\* retrieve all identity attributes defined by Dataspace Governance Authority, marking the attributes assigned to the caller participant agent with assigned_to = caller participantID). For the dev cluster this API needs to be replaced by a mock with a fixed list of attributes and for integration replaced by the real API\_
- *valid from: date time picker to select the from value (can optionally not be set)*
- *valid until: date time picker to select the until value (can optionally not be set)*

*It should be possible to add more policies with an add policy button, and the existing ones can be deleted with another button.*

\[https://www.w3.org/TR/odrl-model/\]

Currently no support for ODRL Templates which will likely be part of another release.

AC:

1. The access policy is composed by 4 properties, 2 are mandetory and 2 are optional that the user needs to fill out
2. The user can select the action (read or use) from a dropdown
3. The user can select a security attribute from a dropdown
4. After pressing the "save button" the parameters are passed to the API (SIMPL-2938) and the Access policie(s) are attached to the SD

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-936 - A Provider assigns access policies to a new resource description by using policy template via UI](../README.md) (Epic)

