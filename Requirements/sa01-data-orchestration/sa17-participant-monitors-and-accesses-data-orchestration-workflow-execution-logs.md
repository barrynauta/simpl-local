<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [SA01 - Data orchestration used by a Participant](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/sa01-data-orchestration?ref_type=heads) / 1.7 - Participant monitors and accesses data orchestration workflow execution logs
</div>

# 1.7 - Participant monitors and accesses data orchestration workflow execution logs

## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/17-participant-monitors-and-accesses-data-orchestration-workflow-execution-logs](https://simpl-programme.ec.europa.eu/book-page/17-participant-monitors-and-accesses-data-orchestration-workflow-execution-logs)

## Description

Simpl shall provide capabilities that enable the Participant to observe and track the execution of data orchestration workflows.

Issue ID: SIMPL-19292. Status at time of capture (15 September 2026): Proposed.

## Detailed Requirements

- **1.7.1 - Participant captures data orchestration workflow execution logs**: Simpl shall provide capabilities to capture and store detailed execution logs of data orchestration workflows. Logs shall be made available to Participants during data orchestration workflow execution and retrospectively for auditing, troubleshooting, and compliance purposes. (SIMPL-19321) [Details](https://simpl-programme.ec.europa.eu/book-page/161-participant-captures-data-orchestration-workflow-execution-logs)
- **1.7.2 - Participant monitors a data orchestration workflow**: Simpl shall provide monitoring capabilities that enable the Participant to observe the execution of data orchestration workflows, both during execution and retrospectively, including access to execution logs, data orchestration workflow status indicators, error and exception reporting, and historical run data for audit and troubleshooting purposes. Logs and status information shall be visible as they are produced by the services, and only to Participants who are authorized to view them. Execution logs and historical monitoring data shall remain available for authorized Participants even if the corresponding data orchestration workflow has been deleted, ensuring auditability and traceability. (SIMPL-19322) [Details](https://simpl-programme.ec.europa.eu/book-page/162-participant-monitors-data-orchestration-workflow)
