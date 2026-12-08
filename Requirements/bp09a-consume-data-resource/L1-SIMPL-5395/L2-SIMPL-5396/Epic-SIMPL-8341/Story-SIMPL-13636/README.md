<!--
key: SIMPL-13636
type: Story
summary: "[API] Resource Destination Address Validation Upon Consumer Resource Transfer"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-8341]
created: 2025-05-27
updated: 2026-12-01
-->

# SIMPL-13636 - [API] Resource Destination Address Validation Upon Consumer Resource Transfer

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-5395](../../../README.md) (L1) › [SIMPL-5396](../../README.md) (L2) › [SIMPL-8341](../README.md) (Epic) › SIMPL-13636 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** consumer,

**I want to** validate the resource destination address submitted through the selected template,

**So that** I can ensure the address is correct and complete before initiating the transfer process.

**Acceptance Criteria**:

- **AC1 – Successful Validation**\
  *Given* the fields of the selected resource destination template are displayed in the UI\
  *When* I fill in all **required fields** with **valid input** (correct data type, format, and completeness)\
  *And* I click the **"Next step"** button\
  *Then* the **provided resource destination is validated** against the selected template\
  *And* the **resource destination is passed to the transfer process**\
  *And* I see the **status of the transfer process**
- **AC2 – Validation Errors on Incomplete or Invalid Input**\
  *Given* the fields of the selected resource destination template are displayed in the UI\
  *When* I do **not fill in one or more required fields**\
  *Or* I **enter data in an incorrect type or format**\
  *And* I click the **"Next step"** button\
  *Then* the system displays a **validation error message** indicating which fields are **missing or invalid**\
  *And* the **submission is blocked**\
  *And* the **resource transfer process is not initiated**

**Figma Reference**:

[Mockup - Contract and Transfer UI](https://www.figma.com/design/Ofjm9EnbJ3q45RjFuMRdlt/Catalogue--negotiation-and-transfer-UX-UI?node-id=2-15359&t=FbAzUeXt3V1azXA4-0)

**Confluence Page (including conceptual Data Model):**

\[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8341 - A Consumer defines the resource destination address for resource sharing](../README.md) (Epic)

