<!--
key: SIMPL-18334
type: Story
summary: "[API] Participant agent background job syncs credentials and conditionally auto-installs based on automatic-renewal"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-09-12
updated: 2026-12-01
-->

# SIMPL-18334 - [API] Participant agent background job syncs credentials and conditionally auto-installs based on automatic-renewal

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-18334 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

participant agent service running for an onboarded dataspace participant

**I want to**

periodically fetch all credentials issued to my participant from the Dataspace Governance Authority, and, if automatic renewal is enabled for my participant, auto-install the most recent valid credential not yet installed

**So that**

the participant’s credentials stay current without manual action when auto-renewal is allowed

**Acceptance Criteria:**

1. **GIVEN** the background synchronisation process is active\
    **WHEN** it runs according to its configured interval\
    **THEN** it retrieves the list of all credentials issued to the participant from the Dataspace Governance Authority.
2. **GIVEN** the participant’s issued credentials are retrieved\
    **WHEN** they are processed\
    **THEN** the participant agent updates its local record of available credentials to match the authoritative list.
3. **GIVEN** that one or more valid credentials exist for the participant\
    **AND** automatic renewal is enabled for the participant\
    **WHEN** the synchronisation process runs\
    **THEN** the participant agent installs the most recent valid credential that is not yet installed, making it the active credential.
4. **GIVEN** that one or more valid credentials exist for the participant\
    **AND** automatic renewal is disabled for the participant\
    **WHEN** the synchronisation process runs\
    **THEN** no credential is installed automatically\
    **AND** only the local record of credentials is updated.
5. **GIVEN** the automatic renewal configuration for the participant cannot be retrieved\
    **WHEN** the synchronisation process runs\
    **THEN** the participant agent does not perform any credential installation\
    **AND** records an error describing the failure.
6. **GIVEN** one or more valid credentials are found and installed\
    **WHEN** the installation is successful\
    **THEN** the newly installed credential becomes the active credential\
    **AND** previously installed credentials remain available as historical records.
7. **GIVEN** an error occurs during synchronisation or installation (e.g., authorization issue or communication failure)\
    **WHEN** the process runs\
    **THEN** the participant agent records the error with the time and reason\
    **AND** continues processing in the next scheduled cycle without retrying immediately.
8. **GIVEN** I am an administrator allow to configure the operational parameters for the automatic renewal service\
    **WHEN** I configure the schedule or operational parameters for the automatic renewal service\
    **THEN** the new configuration takes effect automatically on the next scheduled execution, without requiring code changes.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

