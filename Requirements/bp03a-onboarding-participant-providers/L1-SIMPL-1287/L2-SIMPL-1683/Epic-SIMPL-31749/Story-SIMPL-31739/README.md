<!--
key: SIMPL-31739
type: Story
summary: "[API][IMPROVEMENT] Governance Authority reads the organization agent's public url from the participants' list"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31749]
created: 2026-08-14
updated: 2026-12-01
-->

# SIMPL-31739 - [API][IMPROVEMENT] Governance Authority reads the organization agent's public url from the participants' list

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1683](../../README.md) (L2) › [SIMPL-31749](../README.md) (Epic) › SIMPL-31739 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story improves SIMPL-1123. It allows the retrieval of the organization agent's public URL. The public gateway url is provided to the authority via Tier 2 communication. This URL will be used for verifiable credential issuance to the participant.*

---

**As a** Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, or Tier 2 authorisation operator (NOTARY) role, or Applicant (APPLICANT) role

**I want to**  via API, retrieve participants' agents' public URL

**So that** I can use this information during Verifiable Credential Issuance

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the IATTR_M or NOTARY ROLE\
    **AND** the participant has updated its agent's public URL\
    **WHEN** I invoke the GET /tier1/v2/participants\
    **AND** the body of the response contains the participant\
    **THEN** the participant in the list contains the publicGatewayUrl field
2. **GIVEN** I am an authenticated user with the IATTR_M or NOTARY ROLE\
    **AND** the participant has updated its agent's public URL\
    **WHEN** I invoke the GET /tier1/v2/participants\
    **AND** I specified a search filter (publicGatewayUrl) (1)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of participants that match the filter criteria
3. **GIVEN** I am an authenticated user with the IATTR_M or NOTARY ROLE\
    **AND** the participant has updated its agent's public URL\
    **WHEN** I invoke the GET /tier1/v2/participants\
    **AND** I specified a search filter (publicGatewayUrl)\
    **AND** the filter does not match any registered participant\
    **THEN** I receive a 200 OK response\
    **AND** I receive an empty paginated list
4. **GIVEN** that I am logged in with the IATTR_M or NOTARY ROLE\
    **AND** the participant has updated its agent's public URL\
    **WHEN** I invoke the GET /tier1/v2/participant/{participantId}\
    **THEN** the body of the response contains the publicGatewayUrl field
5. **GIVEN** that I am logged in with the APPLICANT role\
    **AND** my participant has updated its agent's public URL\
    **WHEN** I invoke the GET /tier1/v2/participant/{participantId} for my participant\
    **THEN** the body of the response contains the publicGatewayUrl field

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31749 - Governance Authority issues credentials to approved data space participant (Extension)](../README.md) (Epic)

