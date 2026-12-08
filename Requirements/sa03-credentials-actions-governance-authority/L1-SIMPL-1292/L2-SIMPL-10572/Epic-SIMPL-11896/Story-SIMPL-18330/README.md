<!--
key: SIMPL-18330
type: Story
summary: "[API] Background service issuing renewed credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11896]
created: 2025-09-12
updated: 2026-12-01
-->

# SIMPL-18330 - [API] Background service issuing renewed credentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11896](../README.md) (Epic) › SIMPL-18330 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority

**I want to**

run a background service that checks all participants with an active automatic renewal configuration (either the dataspace-wide default or a participant-specific override), and when a participant's active credential expiry date reaches the configured threshold, automatically issue a new credential using the stored CSR

**So that**

participants with automatic renewal enabled always have valid credentials without requiring manual intervention

**Acceptance Criteria:**

1. **GIVEN** the automatic renewal service runs on its scheduled interval\
    **WHEN** it executes\
    **THEN** it identifies all participants that have automatic renewal enabled, using either their participant-specific configuration or the dataspace-wide default.
2. **GIVEN** a participant whose automatic renewal is enabled\
    **AND** the participant’s active credential expiry date is within the configured daysBeforeRenewal threshold\
    **WHEN** the automatic renewal service runs\
    **THEN** a new credential is issued for that participant using the stored CSR
3. **GIVEN** a participant whose automatic renewal is not enabled\
    **WHEN** the automatic renewal service runs\
    **THEN** no renewal action is taken for that participant
4. **GIVEN** the automatic renewal service processes multiple participants\
    **WHEN** some renewals succeed and others fail\
    **THEN** successful renewals are completed\
    **AND** any failed renewals are recorded for review without affecting successful ones
5. **GIVEN** an error occurs while processing a participant’s renewal\
    **WHEN** the error is detected\
    **THEN** the service records an error entry including the participant’s identifier and a description of the issue.
6. **GIVEN** that I am an administrator allow to configure the operational parameters for the automatic renewal service\
    **WHEN** I configure the schedule or operational parameters for the automatic renewal service\
    **THEN** the new configuration takes effect automatically on the next scheduled execution, without requiring code changes.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11896 - Dataspace Governance Authority - Setting up auto renewal policy for credentials](../README.md) (Epic)

