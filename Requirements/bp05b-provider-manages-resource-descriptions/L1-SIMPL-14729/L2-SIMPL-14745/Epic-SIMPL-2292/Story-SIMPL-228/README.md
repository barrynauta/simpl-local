<!--
key: SIMPL-228
type: Story
summary: "[UI] Create UI frontend for XFSC catalogue - Dialog add resource"
status: DevTeam PBI is ready for Implementation check
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-2292]
created: 2024-04-25
updated: 2026-12-01
-->

# SIMPL-228 - [UI] Create UI frontend for XFSC catalogue - Dialog add resource

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14729](../../../README.md) (L1) › [SIMPL-14745](../../README.md) (L2) › [SIMPL-2292](../README.md) (Epic) › SIMPL-228 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

'{+}**As a**{+} service provider **I want** publish a SD of a service resource **so that** my service offering can be looked up and queried by Consumers.

**Linked Sovereign X US ID:** TAE_US_035, TAE_US_036, TAE_US_037, TAE_US_038

+**Technical specification:**+

Create UI frontend for XFSC catalogue to store and publish a SD in a catalogue.

The UI should be able to import an sign JSON-LD document and with a button publish it to the catalog. The result of the publication (either success or in case of failure a message with the reason) should be shown to the provider. The front end also contains the feature to log in which is required to get the token to use the catalog backend.

+**Mock Up:**+

mock up docu

  *\[image: mockup_publish.png\]*

+**Acceptance Criteria:**+

**1. A service provider can store/publish a self description  of a service offering**

**2. Three different types of Service Offerings can be published (APP, Data and Infra)**

**3. Invalid SD are rejected**

**4. The Federated Catalogue accepts theses created SD**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2292 - A Provider signs and submits a new Resource description or a new version of a Resource description](../README.md) (Epic)

