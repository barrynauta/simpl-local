<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [SA01 - Data orchestration used by a Participant](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/sa01-data-orchestration?ref_type=heads) / 1.5 - Participant executes a data orchestration workflow
</div>

# 1.5 - Participant executes a data orchestration workflow

## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/15-participant-executes-data-orchestration-workflow](https://simpl-programme.ec.europa.eu/book-page/15-participant-executes-data-orchestration-workflow)

## Description

Simpl-Open shall support a Participant to start the execution of a data orchestration workflow by using the triggering mechanism configured during its creation. Simpl-Open shall give feedback to the user about the success or failure of the execution.

Issue ID: SIMPL-19291. Status at time of capture (15 September 2026): Proposed.

## Detailed Requirements

- **1.5.1 - Participant executes data orchestration workflows automatically based on time**: Simpl shall provide capabilities that enable the Participant to start the execution of an already created data orchestration workflow through a time-based triggering mechanism, such as scheduled intervals or calendar-based conditions. (SIMPL-19320) [Details](https://simpl-programme.ec.europa.eu/book-page/151-participant-executes-data-orchestration-workflows-automatically-based-time)
- **1.5.2 - Participant executes data orchestration workflows automatically based on events**: Simpl shall provide capabilities that enable the Participant to start the execution of an already created data orchestration workflow through an event-based triggering mechanism.At least the following triggering options shall be supported: During consumption of an input dataset; Input dataset change (SIMPL-19319) [Details](https://simpl-programme.ec.europa.eu/book-page/152-participant-executes-data-orchestration-workflows-automatically-based-events)
- **1.5.3 - Participant manually executes a data orchestration workflow**: Simpl shall provide capabilities that enable the Participant to manually start the execution of an already created data orchestration workflow. (SIMPL-19318) [Details](https://simpl-programme.ec.europa.eu/book-page/153-participant-manually-executes-data-orchestration-workflow)
