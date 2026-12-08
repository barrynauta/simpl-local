<!--
key: SIMPL-531
type: Epic
summary: "[ENABLER] Set-up the base standard ELK infrastructure"
status: Ready for validation and verification
priority: High
epic_name: "[ENABLER] Set-up the base standard ELK infrastructure"
requirement_type: [Functional]
release: [Minor Release Q3-2024]
parents: [SIMPL-2949]
children: [SIMPL-561, SIMPL-562, SIMPL-563, SIMPL-564, SIMPL-565, SIMPL-567]
created: 2024-05-29
updated: 2026-12-01
-->

# SIMPL-531 - [ENABLER] Set-up the base standard ELK infrastructure

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2953](../../README.md) (L1) › [SIMPL-2949](../README.md) (L2) › SIMPL-531 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **\[ENABLER\] Set-up the base standard ELK infrastructure**

<!-- field: description -->
## Description

Set-up the automated deployment of an empty Elastic stack, to enable the Observability, Monitoring, Reporting and Auditing functions of the Simpl-Open product stack.

Latest Elastic ELK stack version 8.x will be used

- ElasticSearch - search engine and data storage
- LogStash - data ingestion
- Kibana - reporting
- K8S operator - automated containerised product deployment

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2949 - A Participant logs business actions when they are performed](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-561 - \[ENABLER\] set-up DEV environment for the Monitoring team](Story-SIMPL-561/README.md) (Story)
- 🔗 [SIMPL-562 - \[ENABLER\] set-up ELK COTS deployment mechanism](Story-SIMPL-562/README.md) (Story)
- 🔗 [SIMPL-563 - \[ENABLER\] Get Elastic ELK images](Story-SIMPL-563/README.md) (Story)
- 🔗 [SIMPL-564 - \[ENABLER\] Get common tools required for ELK operations](Story-SIMPL-564/README.md) (Story)
- 🔗 [SIMPL-565 - \[ENABLER\] Set-up for ingress controller for ELK products](Story-SIMPL-565/README.md) (Story)
- 🔗 [SIMPL-567 - \[ENABLER\] Deploy ELK with Argo CD on DEV](Story-SIMPL-567/README.md) (Story)

