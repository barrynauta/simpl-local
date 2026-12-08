<!--
key: SIMPL-32181
type: Story
summary: "[IMPROVEMENT] Governance Authority tracks onboarding requests status changes via business logs"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31422]
created: 2026-08-27
updated: 2026-12-01
-->

# SIMPL-32181 - [IMPROVEMENT] Governance Authority tracks onboarding requests status changes via business logs

> **Trace:** [SA10 · SIMPL-31414](../../../../README.md) (L0) › [SIMPL-31412](../../../README.md) (L1) › [SIMPL-31413](../../README.md) (L2) › [SIMPL-31422](../README.md) (Epic) › SIMPL-32181 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*Before the business logs were consolidated, an event log table (\[REDACTED\]) has been implemented in the onboarding backend component. This table keeps track of status changes and inserted comments. Given that:*

1. *Business Logs are consolidated via \[https://code.europa.eu/simpl/simpl-open/administration/observability/logging/common-logging/common-logging-java-utils\]*
2. *The event log table is only used to write events, but is not used, exposed or read*
3. *The comments are now notified via email to the notaries and the applicants*

*We want to:*

- *Log status changes via business logs \[https://code.europa.eu/simpl/simpl-open/administration/observability/logging/common-logging/common-logging-java-utils\] (this issue)*
- *Remove the event_log table (SIMPL-32182)*
- *Avoid logging comment in business logs, as their content is now sent via email and are not actual business actions to track*

*This story deprecates SIMPL-6619 and SIMPL-6620.*

*The onboarding request state machine is dcumented here: \[REDACTED\]*

---

**As a**

Governance Authority

**I want to**

automatically store a business log when the status of an onboarding request changes

**so that**

I can ensure accountability and traceability of onboarding request status changes

**Acceptance Criteria**

1. **GIVEN** that I am a user with the APPLICANT role\
    **WHEN** I create an onboarding request\
    **THEN** a business log is created\
    **AND** the business log contains the identifier of the onboarding request, the organisation name and the participant type, the identifier of the applicant account, an actor field valued to USER\
    **AND** the business operation is ONBOARDING_REQUEST_CREATED
2. **GIVEN** an onboarding request is present in the system\
    **WHEN** an onboarding request status changes \
    **AND** the action is triggered by a user from the onboarding UI\
    **THEN** a business log is created\
    **AND** the business log contains the identifier of the onboarding request, the organisation name and the participant type, the identifier of the user that updated the status, the previous status, the new status and an actor field valued to USER\
    **AND** the business operation is ONBOARDING_REQUEST_STATUS_CHANGE
3. **GIVEN** an onboarding request is present in the system\
    **WHEN** an onboarding request status changes \
    **AND** the action is triggered by the onboarding request evaluation engine (rule evaluation jobs or automatic validation/rejection jobs)\
    **THEN** a business log is created\
    **AND** the business log contains the identifier of the onboarding request, the organisation name and the participant type, the previous status, the new status and an actor field valued to SYSTEM\
    **AND** the business operation is ONBOARDING_REQUEST_STATUS_CHANGE

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31422 - Governance Authority deletes onboarding requests](../README.md) (Epic)

