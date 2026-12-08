<!--
key: SIMPL-462
type: Epic
summary: Tier2 credential status page
status: Internal QA check
priority: Medium
epic_name: Tier2 credential status page
requirement_type: [Functional]
release: [Minor Release Q3-2024]
parents: [SIMPL-1687]
children: [SIMPL-284, SIMPL-285, SIMPL-327, SIMPL-328, SIMPL-479, SIMPL-3907, SIMPL-3908, SIMPL-4610, SIMPL-4611, SIMPL-5150, SIMPL-17650, SIMPL-17686, SIMPL-17947]
created: 2024-05-28
updated: 2026-12-01
-->

# SIMPL-462 - Tier2 credential status page

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1287](../../README.md) (L1) › [SIMPL-1687](../README.md) (L2) › SIMPL-462 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Tier2 credential status page**

<!-- field: description -->
## Description

**As A**

dataspace participant

**I want to**

have a status page about Tier2 credentials

**So that**

I can review my information in the credential. Those are: option used, OU, City, CN, FQDN, and assigned identity attributes

**Acceptance Criteria**

- **Given that a dataspace participant without a specific role attempts to verify the secure connection to the Dataspace Governance Authority, when they initiate the verification process, then the system confirms whether a secure connection exists and provides limited or no identity attribute information.**
- **Given that a dataspace participant with a specific role attempts to verify the secure connection to the Dataspace Governance Authority, when they initiate the verification process, then the system confirms the secure connection and displays detailed information, including the user’s identity attributes.**
- **Given that the Dataspace Governance Authority is unavailable, when a dataspace participant attempts to verify the secure connection, then the system detects the unavailability and informs the user with an appropriate error message.**
- **Given that a dataspace participant verifies their secure connection, when they have a specific role and the connection succeeds, then the system displays Tier1-related information, including assigned identity attributes.**
- **Given that an external system or participant agent calls the API to verify the secure connection, when the Dataspace Governance Authority is down, then the API responds with an appropriate status code and error message indicating unavailability.**
- **Given that a dataspace participant attempts to verify the secure connection, when the system processes the request, then it provides a success or failure status based on the connection outcome.**
- **Given that a dataspace participant agent user with a specific role wants to verify the connection, when they request the /echo service from the Dataspace Governance Authority, then the system responds with detailed connection status and relevant identity attributes.**
- **Given that a dataspace participant agent user wants to verify the connection to their own agent, when they request the /echo service from their agent, then the agent responds with its connection status.**
- **Given that a dataspace participant agent user wants to verify the connection to the Dataspace Governance Authority, when they request the /echo service from the Dataspace Governance Authority, then the system responds with a status indicating whether the connection is successful.**
- **Given that a dataspace participant agent user with a specific role wants to verify the connection to their own agent, when they request the /echo service from their agent, then the agent responds with a detailed status, including identity attributes where applicable.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1687 - Credentials installation and review - status and information](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-284 - \[UI\] Dataspace participant agent user with specific role request the own agent "/echo" service](Story-SIMPL-284/README.md) (Story)
- 🔗 [SIMPL-285 - \[UI\] Dataspace participant agent user request the dataspace governance authority "/echo" service](Story-SIMPL-285/README.md) (Story)
- 🔗 [SIMPL-327 - \[UI\] Dataspace participant agent user request the own agent "/echo" service](Story-SIMPL-327/README.md) (Story)
- 🔗 [SIMPL-328 - \[UI\] Dataspace participant agent user with specific role request the dataspace governance authority "/echo" service](Story-SIMPL-328/README.md) (Story)
- 🔗 [SIMPL-479 - \[UI\] Verify secure connection to Dataspace Governance Authority](Story-SIMPL-479/README.md) (Story)
- 🔗 [SIMPL-3907 - \[UI\] Verify secure connection to Dataspace Governance Authority - user without specific role](Story-SIMPL-3907/README.md) (Story)
- 🔗 [SIMPL-3908 - \[UI\] Verify secure connection to Dataspace Governance Authority - user with specific role](Story-SIMPL-3908/README.md) (Story)
- 🔗 [SIMPL-4610 - \[UI\] \[IMPROVEMENT\] Verify secure connection to Dataspace Governance Authority - authority is down](Story-SIMPL-4610/README.md) (Story)
- 🔗 [SIMPL-4611 - \[UI\] \[IMPROVEMENT\] Verify secure connection to Dataspace Governance Authority - Tier1 information shows the users identity attributes](Story-SIMPL-4611/README.md) (Story)
- 🔗 [SIMPL-5150 - \[API\] Verify secure connection to Dataspace Governance Authority - authority is down](Story-SIMPL-5150/README.md) (Story)
- 🔗 [SIMPL-17650 - \[API\] Participant user retrieves dataspace echo diagnostics](Story-SIMPL-17650/README.md) (Story)
- 🔗 [SIMPL-17686 - \[API\] Dataspace participant agent retrieves its information and identity attributes](Story-SIMPL-17686/README.md) (Story)
- 🔗 [SIMPL-17947 - \[UI\]\[REFACTOR\] Verify secure connection to Dataspace Governance Authority](Story-SIMPL-17947/README.md) (Story)

