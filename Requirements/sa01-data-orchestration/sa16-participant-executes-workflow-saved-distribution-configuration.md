<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [SA01 - Data orchestration used by a Participant](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/sa01-data-orchestration?ref_type=heads) / 1.6 - Participant executes workflow on saved distribution configuration
</div>

# 1.6 - Participant executes workflow on saved distribution configuration

## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/16-participant-executes-workflow-saved-distribution-configuration](https://simpl-programme.ec.europa.eu/book-page/16-participant-executes-workflow-saved-distribution-configuration)

## Description

Simpl-Open shall execute the workflow using the distribution model and infrastructure target saved during workflow definition.

Issue ID: SIMPL-30560. Status at time of capture (15 September 2026): Proposed.

## Detailed Requirements

- **1.6.1 - Participant executes workflow on saved distribution configuration with pre-dispatch validation**: At workflow run start, Simpl-Open shall load the workflow's saved distribution model and execution cluster, validate connectivity and authorisation for that target, and dispatch execution through the configured orchestration platform only if validation succeeds. (SIMPL-30562) [Details](https://simpl-programme.ec.europa.eu/book-page/161-participant-executes-workflow-saved-distribution-configuration-pre-dispatch)
