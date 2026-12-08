<!--
key: SIMPL-27546
type: Story
summary: "[UI] Visualize destination address templates for app consumption (App Orchestration)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-24265]
created: 2026-05-13
updated: 2026-12-01
-->

# SIMPL-27546 - [UI] Visualize destination address templates for app consumption (App Orchestration)

> **Trace:** [SA08 · SIMPL-25627](../../../../README.md) (L0) › [SIMPL-25631](../../../README.md) (L1) › [SIMPL-25640](../../README.md) (L2) › [SIMPL-24265](../README.md) (Epic) › SIMPL-27546 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Consumer Participant |
| I want | to visualize and use the destination address templates associated with the app sharing method defined in the selected resource description |
| so that | I can configure the required parameters for the destination address template during app consumption. |

### Technical details

SD‑Tooling allows consumer users to visualize and select the **destination address templates** associated with the **app sharing methods configured for application consumption**.

Templates are exposed according to the selected **app consumption sharing method** and define the structure of the data to be provided during the application consumption process.

The supported sharing methods for app consumption are:

- `APP_DEPLOYER`
- `PROVIDER_HOSTED_AUTOMATIC`
- `PROVIDER_HOSTED_MANUAL`

The association logic is implemented by reusing the existing template mechanism based on **resource destination addresses**.

After selecting an app sharing method on sd-tooling (provider side), the catalogue-ui retrieves and exposes the **destination address templates applicable to that sharing method**.

Templates are defined using `jsonSchema` and `jsonSchemaUI`, which determine the fields to be rendered by the frontend.

The frontend retrieves these schemas through the already available **Resource Address Management APIs** and builds the UI dynamically based on the selected destination address template.

**ACCEPTANCE CRITERIA**

##### Destination address templates are displayed based on the application sharing method

**Given** I am a Consumer user

**And** I have selected an application resource description

**And** the selected resource description defines an app sharing method

**When** I initialize the consumption flow for this resource description

**Then** Simpl-Open retrieves the destination address templates associated with the app sharing method defined in the selected resource description

**And** Simpl-Open displays the list of available destination address templates

**And** I can select one of the displayed destination address templates for the destination address configuration

---

##### No destination address templates exist for the defined sharing method

**Given** I am a Consumer user

**And** I have selected an application resource description

**And** the selected resource description defines an app sharing method

**When** I initialize the consumption flow for this resource description

**And** no destination address templates are associated with the defined app sharing method

**Then** Simpl-Open informs me that no destination address templates are available for the selected application

**And** I cannot proceed with the destination address configuration step

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24265 - A Provider links and configures a workflow for an application resource](../README.md) (Epic)

