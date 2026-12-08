<!--
key: SIMPL-25008
type: Story
summary: "[UI] Governance authority manages public identity attributes"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24949]
created: 2026-03-12
updated: 2026-12-01
-->

# SIMPL-25008 - [UI] Governance authority manages public identity attributes

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10192](../../../README.md) (L1) › [SIMPL-1612](../../README.md) (L2) › [SIMPL-24949](../README.md) (Epic) › SIMPL-25008 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* (T2IAA_M) role in the Dataspace Governance Authority, viewing the list of identity attributes of my dataspace

**I want to**

view and mark each of my custom identity attributes as public or non-public

**So that**

I can control which attributes are visible to external Governance Authorities and therefore available for federation mapping.

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the T2IAA_M\
    **WHEN** I open the page that shows the list of the identity attributes\
    **THEN** I see a new column with header "Public" (next to the Built-in column)\
    **AND** in each row I can see Yes or No depending on the value of the public property
2. **GIVEN** that I am logged in with the T2IAA_M\
    **WHEN** I open the page that shows the list of the identity attributes\
    **AND** click on the button to update an identity attribute\
    **THEN** I see a toggle that allows me to change the value of the "public" property
3. **GIVEN** that I am logged in with the T2IAA_M\
    **WHEN** I open the page that shows the list of the identity attributes\
    **AND** click on the button to save an updated identity attribute\
    **THEN** the identity attribute is saved\
    **AND** the public property updated accordingly
4. **GIVEN** that I am logged in with the T2IAA_M\
    **WHEN** I mark the identity attribute as public in the identity attribute creation page\
    **AND** save the new identity attribute\
    **THEN** the identity attribute is saved and marked as public

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24949 - Governance Authority marks identity attributes as public](../README.md) (Epic)

