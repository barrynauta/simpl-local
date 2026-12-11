<!--
key: SIMPL-4736
type: Story
summary: Save the business monitoring dashboard as code
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-4737]
created: 2024-09-16
updated: 2026-12-01
-->

# SIMPL-4736 - Save the business monitoring dashboard as code

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2918](../../../README.md) (L1) › [SIMPL-4417](../../README.md) (L2) › [SIMPL-4737](../README.md) (Epic) › SIMPL-4736 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As an IT administrator

I want to have a pre-configured business monitoring dashboard available as code artefact

so that I can import it in a new Kibana installation.

+**Technical Description**+

Export the Business Monitoring Dashboard from Kibana as JSON and version it in GitLab.

Verify the exported JSON can be imported in Kibana.

+**Acceptance Criteria**+

- The business monitoring dashboard is stored as JSON in GitLab.
- Import dashboard works properly
- The JSON file can be imported in Kibana and it generates automatically the dashboard. Check if possible to import JSON in different environments
- Document for users, how to modify, re-import dashboard

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-4737 - A Participant deploys pre-configured dashboards for monitoring](../README.md) (Epic)

