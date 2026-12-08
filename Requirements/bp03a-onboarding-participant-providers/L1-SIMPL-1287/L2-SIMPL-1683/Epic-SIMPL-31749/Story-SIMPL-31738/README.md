<!--
key: SIMPL-31738
type: Story
summary: "[API][IMPROVEMENT] Governance Authority stores the organization agent's public url upon authority initialization"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31749]
created: 2026-08-14
updated: 2026-12-01
-->

# SIMPL-31738 - [API][IMPROVEMENT] Governance Authority stores the organization agent's public url upon authority initialization

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1683](../../README.md) (L2) › [SIMPL-31749](../README.md) (Epic) › SIMPL-31738 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story improves SIMPL-14411 and allows the publicGatewayUrl field to be stored during authority initialisation.*

---

**As a** governance authority dataspace agent component

**I want to** via API, create a participant of type authority along with its public gateway URL

**So that** the participant of type authority is registered in the dataspace with a valid, persistent public gateway URL from the moment of creation

**Acceptance Criteria**

1. **GIVEN** I am a Governance Authority agent component\
    **WHEN** I invoke the POST /tier1/v2/participants (i.e. during authority initialization)\
    **AND** the request body contains the publicGatewayUrl field\
    **AND** isAuthority is true\
    **THEN** I receive a 201 Created response\
    **AND** the publicGatewayUrl is stored as part of the participant profile\
    **AND** the body of the response contains the *publicGatewayUrl* passed in the request
2. **GIVEN** I am a Governance Authority agent component\
    **WHEN** I invoke the POST /tier1/v2/participants\
    **AND** isAuthority is true\
    **AND** the request body does NOT contain the *publicGatewayUrl* field\
    **THEN** I receive a 400 Bad Request (with type urn:problem-type:simpl:badRequest:authorityInitBadRequest as documented in the OpenAPI)
3. **GIVEN** I am a Governance Authority agent component\
    **WHEN** I invoke the POST /tier1/v2/participants\
    **AND** isAuthority is false\
    **AND** the request body contains the publicGatewayUrl field (with type urn:problem-type:simpl:badRequest:participantCreationBadRequest as documented in the OpenAPI)\
    **THEN** I receive a 400 Bad Request
4. **GIVEN** that I am logged in with the APPLICANT role\
    **WHEN** I invoke POST /tier1/v2/participants\
    **AND** the body of the request contains a *publicGatewayUrl* that is not in URL format\
    **THEN** I receive a 400 Bad Request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31749 - Governance Authority issues credentials to approved data space participant (Extension)](../README.md) (Epic)

