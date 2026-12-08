<!--
key: SIMPL-6248
type: Story
summary: "[API] Automatic rejection of stale onboarding requests"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2223]
created: 2024-10-16
updated: 2026-12-01
-->

# SIMPL-6248 - [API] Automatic rejection of stale onboarding requests

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1679](../../README.md) (L2) › [SIMPL-2223](../README.md) (Epic) › SIMPL-6248 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace governance authority

**I want to**

run a background service to identify onboarding requests in the state "IN PROGRESS" (see the onboarding request state machine) that have an expiration timeframe (see \`OnboardingRequest\` entity in \[REDACTED\] set and have received no updates from the applicant dataspace participant before the expiration.

**So that**

Stale onboarding requests are automatically rejected without requiring an action by the NOTARY

**Acceptance Criteria**

1. **The background service runs periodically (configurable frequency via cron expression) and detects all the onboarding requests that are in the IN PROGRESS state and where no state changes have been registered before the expired timeframe. The expiration time is calculated by adding the onboarding request expiration_timeframe (expressed in seconds) to the time of the last state change of the onboarding request (see SIMPL-6273).**
2. **Onboarding requests that meet the criteria are automatically transitioned to the REJECTED state.**
3. **The background service adds a rejection cause (SIMPL-4697) informing that the onboarding request has been closed due to inactivity.**
4. **The system must prevent concurrent executions of the same job in a clustered environment.**
5. **If a batch job fails, the system logs an ERROR-level message containing details about the error.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2223 - Background service rejecting onboarding requests after expiration timeframe](../README.md) (Epic)

