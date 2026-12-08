<!--
key: SIMPL-25007
type: Story
summary: "[API] Governance authority manages public identity attributes"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24949]
created: 2026-03-12
updated: 2026-12-01
-->

# SIMPL-25007 - [API] Governance authority manages public identity attributes

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10192](../../../README.md) (L1) › [SIMPL-1612](../../README.md) (L2) › [SIMPL-24949](../README.md) (Epic) › SIMPL-25007 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* (T2IAA_M) role in the Dataspace Governance Authority

**I want**

to view and mark each of my custom identity attributes as public or non-public

**So that**

I can control which attributes are visible to external Governance Authorities and therefore available for federation mapping.

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the T2IAA_M role \
    **WHEN** I call GET tier1/v2/identityAttributes\
    **AND** the response status is 200 OK\
    **THEN** each identity attribute in the returned list includes a non-null field named "public" of type boolean
2. **GIVEN** that I am logged in with the T2IAA_M role \
    **WHEN** I call POST tier1/v2/identityAttributes to create a new custom identity attribute\
    **AND** I include the "public" field in the request\
    **AND** the response status is 201 Created\
    **THEN** the created identity attribute includes the "public" field with the value provided in the request
3. **GIVEN** that I am logged in with the T2IAA_M role \
    **WHEN** I call PUT tier1/v2/identityAttributes/{identityAttributeId} to update a custom identity attribute\
    **AND** I include the "public" field in the request\
    **AND** the response status is 204 No Content\
    **THEN** the updated identity attribute includes the "public" field with the value provided in the request
4. **GIVEN** that I am logged in with the T2IAA_M role \
    **WHEN** I call POST tier1/v2/identityAttributes to create a new custom identity attribute\
    **AND** the "public" field is null\
    **AND** the response status is 400 Bad Request
5. **GIVEN** that I am logged in with the T2IAA_M role \
    **WHEN** I call PUT tier1/v2/identityAttributes/{identityAttributeId} to update a custom identity attribute\
    **AND** the "public" field is null\
    **AND** the response status is 400 Bad Request
6. **GIVEN** that I am logged in with the T2IAA_M role \
    **WHEN** I call POST tier1/v2/identityAttributes/import to create a list of new custom identity attributes\
    **AND** the "public" field is null in at least one item in the list\
    **AND** the response status is 400 Bad Request
7. **GIVEN** that I am a participant in the dataspace\
    **WHEN** I call GET tier2/v2/identityAttributes to get the list of identity attribute of the dataspace\
    **THEN** each identity attribute in the returned list includes a non-null field named "public" of type boolean
8. **GIVEN** that I am a participant in the dataspace\
    **WHEN** I call GET tier2/v2/credentials/{credentialId}/identityAttributes to get the list of identity attribute of another participant by credential\
    **THEN** each identity attribute in the returned list includes a non-null field named "public" of type boolean
9. **GIVEN** that I am a participant in the dataspace\
    **WHEN** I call GET tier2/v2/credentials/{credentialId}/identityAttributes to get the list of identity attribute of another participant by participantId\
    **THEN** each identity attribute in the returned list includes a non-null field named "public" of type boolean

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24949 - Governance Authority marks identity attributes as public](../README.md) (Epic)

