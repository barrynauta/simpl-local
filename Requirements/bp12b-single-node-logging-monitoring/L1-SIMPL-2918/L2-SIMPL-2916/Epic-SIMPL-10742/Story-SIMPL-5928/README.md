<!--
key: SIMPL-5928
type: Story
summary: Adjust agent usage monitoring dashboard based on user feedback
status: Ready for DG Acceptance
priority: High
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-10742]
created: 2024-10-08
updated: 2026-12-01
-->

# SIMPL-5928 - Adjust agent usage monitoring dashboard based on user feedback

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2918](../../../README.md) (L1) › [SIMPL-2916](../../README.md) (L2) › [SIMPL-10742](../README.md) (Epic) › SIMPL-5928 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As an IT administrator,

I want to see the agent usage monitoring data on the dashboard in a useful format,

So that, feedback received from the previous sprint can be considered.

+**Technical description**+

- Adjust the agent usage monitoring dashboard (\[\[REDACTED\]),refreshInterval:(pause:!t,value:60000),time:(from:now-2h,to:now\]))) based on the feedback received from users

+**Acceptance criteria**+

Agent usage monitoring dashboards incorporate the feedback:

- **Dashboard Configuration**:
-
  - Names in the dashboards are adjusted to be short and user-friendly (readable for the end-user.
  - Configuration changes are reflected in the dashboards.
- **Error Message Display**:
-
  - A saved search is added to the heartbeat dashboard.
  - Error messages are displayed when a service is down.
- **Filter Implementation**:
-
  - Filters are implemented in the dashboards.
  - Filters allow for specific data visualization by service name or operation.
- **Threshold Lines**:
-
  - Threshold lines in the dashboards are reviewed and adjusted.
  - Threshold lines are meaningful and do not make the charts unreadable.
- **Unit Consistency**:
-
  - Consistent units (milliseconds) are implemented for response times and other metrics across all dashboards.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10742 - A Participant uses pre-configured dashboards for monitoring](../README.md) (Epic)

