<!--
key: SIMPL-5840
type: Story
summary: Adjust business monitoring dashboard based on user feedback
status: Ready for DG Acceptance
priority: High
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-4737]
created: 2024-10-08
updated: 2026-12-01
-->

# SIMPL-5840 - Adjust business monitoring dashboard based on user feedback

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2918](../../../README.md) (L1) › [SIMPL-4417](../../README.md) (L2) › [SIMPL-4737](../README.md) (Epic) › SIMPL-5840 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a -business analyst,- IT admin user at Consumer, Provider or Governance Authority

I want to see the Business Monitoring Dashboard (\[\[REDACTED\]),refreshInterval:(pause:!t,value:60000),time:(from:now-2h,to:now\])) with improvements implemented,

So that the feedback can be considered.

The dashboard should contain a Log Stream panel that display live streaming of the business logs index.

+**Technical description**+

- Adjust the business monitoring dashboard based on user feedback

+**Acceptance criteria**+

**Dashboard Configuration**:

-
  - in the dashboards service names are adjusted to short and clear names and displayed correctly.
  - Configuration changes are reflected in the dashboards.

**Error Message Display**:

-
  - A saved search is added to the heartbeat dashboard.
  - Error messages are displayed when a service is down.

**Filter Implementation**:

-
  - Filters are implemented in the dashboards.
  - Filters allow for specific data visualization{-}`-`

**Unit Consistency**:

-
  - Consistent units (milliseconds) are implemented for response times and other metrics across all dashboards.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-4737 - A Participant deploys pre-configured dashboards for monitoring](../README.md) (Epic)

