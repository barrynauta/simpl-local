<!--
key: SIMPL-2156
type: Epic
summary: Participant requests and installs new credentials
status: In Progress
priority: Low
epic_name: Participant requests and installs new credentials
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
parents: [SIMPL-10594]
children: [SIMPL-12335, SIMPL-12357, SIMPL-12832, SIMPL-12865, SIMPL-13960, SIMPL-14448, SIMPL-14453, SIMPL-14457, SIMPL-15665, SIMPL-17311, SIMPL-17646, SIMPL-17959, SIMPL-18334, SIMPL-18823, SIMPL-18825, SIMPL-18897]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2156 - Participant requests and installs new credentials

> **Trace:** [SA03 · SIMPL-10778](../../../README.md) (L0) › [SIMPL-1292](../../README.md) (L1) › [SIMPL-10594](../README.md) (L2) › SIMPL-2156 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Participant requests and installs new credentials**

<!-- field: description -->
## Description

**As A**

Dataspace participant agent

**I want to**

request for and install new credentials released by the Dataspace Governance Authority

**So that**

I can continue communicating with other participants

**Acceptance Criteria:**

1. **GIVEN** that I am a dataspace participant agent\
    **WHEN** I request new credentials\
    **AND** new credentials have been issued by the Dataspace Governance Authority\
    **THEN** I can download and install the new credentials.
2. **GIVEN** that I am a dataspace participant agent\
    **WHEN** I successfully install new credentials\
    **THEN** the agent switches immediately to using the updated credentials for all communications.
3. **GIVEN** that I am a dataspace participant agent\
    **WHEN** I attempt to install new credentials\
    **THEN** the agent performs checks during installation to confirm the credentials match the participant's identity.
4. **GIVEN** that I am a dataspace participant agent\
    **WHEN** the verification of the new credentials during installation fails\
    **THEN** the installation is aborted.
5. **GIVEN** that I am a dataspace participant agent\
    **WHEN** the installation of new credentials is aborted due to verification failure\
    **THEN** the currently installed credentials remain active and the agent continues operating with them.
6. **GIVEN** that I am a dataspace participant agent\
    **WHEN** the Dataspace Governance Authority configure the automatic credentials renewal\
    **THEN** I periodically check for newly issued credentials intended for renewal.
7. **GIVEN** that I am a dataspace participant agent with automatic credentials renewal enabled\
    **WHEN** new valid credentials are available\
    **THEN** I download and install them automatically, without requiring manual user intervention.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10594 - Participant - Credential Renewal and Deployment](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-12335 - \[UI\]\[IMPROVEMENT\] Participant uploads and installs credentials](Story-SIMPL-12335/README.md) (Story)
- 🔗 [SIMPL-12357 - \[API\] Dataspace Participant agent requests its credentials](Story-SIMPL-12357/README.md) (Story)
- 🔗 [SIMPL-12832 - \[API\] Dataspace participant requests new credential issuance](Story-SIMPL-12832/README.md) (Story)
- 🔗 [SIMPL-12865 - \[UI\] Participant requests new credential issuance from keypair detail page](Story-SIMPL-12865/README.md) (Story)
- 🔗 [SIMPL-13960 - \[API\] Dataspace participant submits CSR to the Dataspace Governance Authority](Story-SIMPL-13960/README.md) (Story)
- 🔗 [SIMPL-14448 - \[API\] Participant agent selects the new credential](Story-SIMPL-14448/README.md) (Story)
- 🔗 [SIMPL-14453 - \[API\] Participant agent triggers a credential renewal process](Story-SIMPL-14453/README.md) (Story)
- 🔗 [SIMPL-14457 - \[API\] Participant agent communicates a new certificate signing request (CSR) to Dataspace Governance Authority](Story-SIMPL-14457/README.md) (Story)
- 🔗 [SIMPL-15665 - \[UI\] Participant installs a credential from the keypair detail view](Story-SIMPL-15665/README.md) (Story)
- 🔗 [SIMPL-17311 - \[API\] Participant installs a credential](Story-SIMPL-17311/README.md) (Story)
- 🔗 [SIMPL-17646 - \[API\] Participant user retrieves the active credential](Story-SIMPL-17646/README.md) (Story)
- 🔗 [SIMPL-17959 - \[UI\]\[REFACTOR\] Participant uploads and installs credentials](Story-SIMPL-17959/README.md) (Story)
- 🔗 [SIMPL-18334 - \[API\] Participant agent background job syncs credentials and conditionally auto-installs based on automatic-renewal](Story-SIMPL-18334/README.md) (Story)
- 🔗 [SIMPL-18823 - \[API\] Participant Tier 2 administrator retrieves the participant's automatic renewal configuration](Story-SIMPL-18823/README.md) (Story)
- 🔗 [SIMPL-18825 - \[API\] Participant Tier 2 administrator sets the participant's automatic renewal configuration](Story-SIMPL-18825/README.md) (Story)
- 🔗 [SIMPL-18897 - \[UI\] Participant configures automatic credential renewal in the agent settings page](Story-SIMPL-18897/README.md) (Story)

