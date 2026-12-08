<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / BP12D: Governance Authority audits data space participants
</div>

# BP12D - Governance Authority audits data space participants

> **Requirements:** [BP12D requirements](README.md): the L0 item, its L1 requirements and the full tree.


## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/bp12d-governance-authority-audits-data-space-participants](https://simpl-programme.ec.europa.eu/book-page/bp12d-governance-authority-audits-data-space-participants)

## Overview

This business process outlines the activities that enable the Governance Authority to monitor compliance with established audit rules. The Governance Authority publishes audit rules that operationalise compliance requirements and specify the logs and metrics that Participants must provide as evidence of adherence.

The required audit data is formally defined within the published audit rules for each Participant type, specifying which logs and/or metrics must be supplied, along with the required format and level of aggregation. In exceptional cases, the Governance Authority may request additional audit data for ad-hoc audits.

Audit logs and metrics are generated from the central log repository of each Participant's Simpl-Open agent based on aggregations and provided to the Governance Authority.

Audit dashboards and reports generate insights into actions of audited Participants related to the audit rules. This workflow applies to all Participants: Consumers, Providers, and the Governance Authority.

It includes the following main steps:

- **Manage audit rules**: creation, updating and deletion of audit rules and the required logs and metrics (and the required aggregations) to verify the audit rules.
- **Request audit logs and metrics from Participants for ad-hoc audits**: exchange of information follows Governance Authority requests for ad-hoc audit data.
- **Create and use audit dashboards**: compilation of audit logs and metrics into custom dashboards for standard auditing and ad-hoc audits.
- **Participants provide audit logs & metrics to the Governance Authority**: definition of aggregations for sharing audit data through their Simpl-Open agent.
- **Create and use audit reports**: compilation of audit data into reports to provide insights.
- **Generate audit alerts**: alerts generated based on configured specific conditions for logs and metrics from the audit log repository.

## Actors

The following actors are involved:

- _Governance Authority_
- _Provider_
- _Consumer_

> In the diagrams, they are described collectively as _Participant_.

## Assumptions

- The Simpl-Open agent is configured to capture all types of logs and metrics in the central log repository of each _Participant_.
- The Simpl-Open agent is configured to persist audit data in the audit logs repository.
- A solution is in place to exchange the logs and metrics between the _Governance Authority_ and the _Participants_.
- A solution is in place for monitoring, alerting and visualising of the data from the audit logs repository.

## Prerequisites

- **Data space is configured**: the _Governance Authority_ has configured the data space catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other vital components (BP02).
- **Participant onboarded**: before the _Participant_ can log & monitor its Simpl-Agent, they should have successfully completed the onboarding business process (BP03A).

![BP12D figure 1](media/bp12d-figure-1.jpg)
*BP12D figure 1 - business process diagram (source page)*

## Process steps

### BP12D.01 Manage audit rules

The _Governance Authority_ establishes the audit rules and the audit data requirements, specifying the data that must be provided to verify compliance with those rules. At this step, the audit rules are created, updated and deleted, when the required logs and metrics together with the required aggregations, are no longer needed to check the audit rules.

### BP12D.02 Notify all Participants about changes to audit rules

The _Governance Authority_ notifies all _Participants_ about the new and updated audit rules and audit data requirements in case of changes to the audit rules. These are published for _Participants_ and data space applicants.

### BP12D.03 Request audit logs and metrics from Participants for ad-hoc audits

The _Governance Authority_ requests additional audit data (including the audit data requirements) for ad-hoc audits from the _Participants_, and _Participants_ can reply to ask for clarifications.

### BP12D.04 Provide requested audit logs and metrics

Based on the established audit rules and ad-hoc request, a _Participant_ defines the required audit data aggregations for providing audit data to the _Governance Authority_ through their Simpl-Open agent.

### BP12D.05 Persist audit logs & metrics

The _Governance Authority_ persists the audit data provided by the _Participants_ in their audit repository.

### BP12D.06 Create and use audit dashboards

The _Governance Authority_ creates and configures custom dashboards by compiling the audit logs and metrics for the purpose of standard auditing and ad-hoc audits.

### BP12D.07 Create and use audit reports

The _Governance Authority_ creates reports to audit _Participants_ of the data space regarding their actions related to both the standard audit rules and the ad-hoc audits. The audit reports are created via UI based on the logs and metrics from the audit repository.

### BP12D.08 Generate audit alerts

The _Governance Authority_ creates and configures audit alerts based on logs and metrics from the audit repository in accordance with the standard audit rules. When an anomaly related to these audit rules is detected in a _Participant_'s actions, the corresponding alert is automatically sent to the configured recipient and stored in the alert repository.

## High-level requirements

| ID | Title | Issue ID | Canonical source |
|----|-------|----------|------------------|
| 12D.1 | The Governance Authority manages audit rules. | SIMPL-24464 | [12d1-…](https://simpl-programme.ec.europa.eu/book-page/12d1-governance-authority-manages-audit-rules) |
| 12D.2 | A Participant consults audit rules. | SIMPL-24470 | [12d2-…](https://simpl-programme.ec.europa.eu/book-page/12d2-participant-consults-audit-rules) |
| 12D.3 | The Governance Authority initiates an ad-hoc audit. | SIMPL-24472 | [12d3-…](https://simpl-programme.ec.europa.eu/book-page/12d3-governance-authority-initiates-ad-hoc-audit) |
| 12D.4 | A Participant provides audit data to the Governance Authority. | SIMPL-24474 | [12d4-…](https://simpl-programme.ec.europa.eu/book-page/12d4-participant-provides-audit-data-governance-authority) |
| 12D.5 | The Governance Authority persists audit data from Participants. | SIMPL-24477 | [12d5-…](https://simpl-programme.ec.europa.eu/book-page/12d5-governance-authority-persists-audit-data-participants) |
| 12D.6 | The Governance Authority audits the actions of Participants related to audit rules. | SIMPL-24479 | [12d6-…](https://simpl-programme.ec.europa.eu/book-page/12d6-governance-authority-audits-actions-participants-related-audit-rules) |
| 12D.7 | The Governance Authority generates audit alerts about the actions of Participants related to audit rules. | SIMPL-24482 | [12d7-…](https://simpl-programme.ec.europa.eu/book-page/12d7-governance-authority-generates-audit-alerts-about-actions-participants-related-audit) |
| 12D.8 | The Governance Authority creates audit reports about the actions of Participants related to audit rules. | SIMPL-24488 | [12d8-…](https://simpl-programme.ec.europa.eu/book-page/12d8-governance-authority-creates-audit-reports-about-actions-participants-related-audit) |

> **Revised on the source site (captured 15 September 2026, not announced in the requirements changelog).** 12D.4 and 12D.5 now speak of "audit data" instead of "logs and metrics": audit data covers aggregated logs and metrics and aggregated usage contract data, and 12D.4.3 (a Participant manages aggregation rules for usage contract data, SIMPL-28888) is new. Slugs of both pages changed accordingly; the files here were renamed to match.
>
> **Status at time of capture (15 September 2026):** every high-level and detailed requirement listed here carries status *Proposed* on the source site.

### Detailed requirements

- [12D.1 - The Governance Authority manages audit rules](bp12d1-governance-authority-manages-audit-rules.md)
- [12D.2 - A Participant consults audit rules](bp12d2-participant-consults-audit-rules.md)
- [12D.3 - The Governance Authority initiates an ad-hoc audit](bp12d3-governance-authority-initiates-ad-hoc-audit.md)
- [12D.4 - A Participant provides audit data to the Governance Authority](bp12d4-participant-provides-audit-data-governance-authority.md)
- [12D.5 - The Governance Authority persists audit data from Participants](bp12d5-governance-authority-persists-audit-data-participants.md)
- [12D.6 - The Governance Authority audits the actions of Participants related to audit rules](bp12d6-governance-authority-audits-actions-participants-related-audit-rules.md)
- [12D.7 - The Governance Authority generates audit alerts about the actions of Participants related to audit rules](bp12d7-governance-authority-generates-audit-alerts-about-actions-participants-related-audit.md)
- [12D.8 - The Governance Authority creates audit reports about the actions of Participants related to audit rules](bp12d8-governance-authority-creates-audit-reports-about-actions-participants-related-audit.md)

## Outcomes

- **Visualise and analyse audit dashboards**: audit custom dashboards are created exclusively for standard audits and ad-hoc audits, with separate dashboards for each type of data collected based on the predefined and agreed audit rules.
- **Visualise and analyse audit alerts**: audit alerts are shared with the assigned recipients as they occur and stored in the alert repository of the Simpl-Open agent. Logs and metrics are stored in a consistent and accessible format in the audit repository.
- **Visualise and analyse audit reports**: logs and metrics are stored in a consistent and accessible format in the audit repository for performing ad-hoc analysis supported by queries and aggregated views (e.g., table, diagrams, etc.) of the collected logs to identify patterns, trends, and anomalies.
