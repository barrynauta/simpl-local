<!--
key: SIMPL-4738
type: Story
summary: Deploy automatically the business monitoring dashboard
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-4737]
created: 2024-09-16
updated: 2026-12-01
-->

# SIMPL-4738 - Deploy automatically the business monitoring dashboard

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2918](../../../README.md) (L1) › [SIMPL-4417](../../README.md) (L2) › [SIMPL-4737](../README.md) (Epic) › SIMPL-4738 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As an IT administrator

I want to deploy automatically the pre-configured business monitoring dashboard

so that I can use it in Kibana.

+**Technical Description**+

Add a step in the ELK deployment Helm chart a post-install hook that fetches the Business Monitoring Dashboard JSON stored in GitLab and loads it in Kibana.

+**Acceptance Criteria**+

- The Business Monitoring Dashboard is loaded automatically in Kibana.
- Dashboards widgets are refreshed with current data, dashboard works as expected
- JSON validation is performed during import to be consistent with Kibana version

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-4737 - A Participant deploys pre-configured dashboards for monitoring](../README.md) (Epic)

