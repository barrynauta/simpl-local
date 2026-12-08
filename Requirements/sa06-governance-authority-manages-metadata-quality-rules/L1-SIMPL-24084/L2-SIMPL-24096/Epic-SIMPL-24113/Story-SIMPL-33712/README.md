<!--
key: SIMPL-33712
type: Story
summary: "[UI] Governance Authority displays the Metadata Quality Profiles"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24113]
created: 2026-09-22
updated: 2026-12-01
-->

# SIMPL-33712 - [UI] Governance Authority displays the Metadata Quality Profiles

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24084](../../../README.md) (L1) › [SIMPL-24096](../../README.md) (L2) › [SIMPL-24113](../README.md) (Epic) › SIMPL-33712 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority End User,

**I want to** see existing Metadata Quality Profiles via the Schema Manager UI,

**so that** I can see the available MQPs

##### Acceptance Criteria

##### AC1 – Vocabulary precondition is met

**Given** the metadata quality vocabulary (dqv:Metric, dqv:Dimension and custom Simpl extensions) has been published and is available in Schema Manager

**When** I navigate to the Metadata Quality Profile section in the Schema Manager UI as a Governance Authority

**Then** the list of existing Metadata Quality Profiles is displayed

**And** an option to upload a new Metadata Quality Profile document is available.

#### Technical Detail

It should display the MQP in a table similar to the one used for Schemas:

*\[image: image-2026-09-22-13-17-37-826.png\]*

- It should use the endpoints defined in \[REDACTED\] to retrieve the information
- it should show the metadata available from the respective endpoint at minimum
  - Name
  - Title
  - resourceType
  - Description
  - Status
  - Creation Time
- In the case no MQP is available it should show and empty table (optionally an messages that no MQP are available)
- In the case an error of the backend was thrown it should show an errror message to the user
- it should provide those actions:
  - **Download**: Use this **/schemas/{schemaName}/qualityProfiles/active** endpoint with schemaName being the resourceType to retrieve the ttl
  - **Versions**: Shows the different versions of the MQP using the metadata from this endpoint **/metadataQualityProfiles/{metadataQualityProfileName}/versions**
  - **New Version**: Forward to a new page that allows upload of a new version via **/metadataQualityProfiles/{metadataQualityProfileName}/versions**
  - **Revoke:** Use **Delete /metadataQualityProfiles/{metadataQualityProfileName}** to revoke the MQP

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24113 - The Governance Authority defines the logic of a new metadata quality rule via the UI and API](../README.md) (Epic)

