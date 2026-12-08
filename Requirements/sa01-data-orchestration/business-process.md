<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [SA01 - Data orchestration used by a Participant](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/sa01-data-orchestration?ref_type=heads)
</div>

# SA01 - Data orchestration used by a Participant

> **Requirements:** [SA01 requirements](README.md): the L0 item, its L1 requirements and the full tree.


## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/sa01-data-orchestration-used-participant](https://simpl-programme.ec.europa.eu/book-page/sa01-data-orchestration-used-participant)

> **Captured 15 September 2026** from the source page as revised on 23 July and 27 August 2026 (requirements changelog 27 Aug: 1.6 and 1.8 new with seven detailed requirements). The revision adds the two-layered service/workflow model, the scheduling options, a sixth step (Define Distribution Model), a new figure, and renumbers the monitoring requirement from 1.6 to 1.7.

## Overview

This supporting activity enables _Providers_ and _Consumers_ to design, execute and monitor traceable and repeatable data processing workflows, facilitating consistent and auditable data transformation activities within the data space. These workflows orchestrate a sequence of services, allowing _Participants_ to automate complex data operations in a structured and governed way. For the _Provider_, the data orchestration capability can also be used for data preparation workflows that include, for example, anonymisation, pseudonymisation or data cleansing steps. For the _Consumer_, it can be used to process already consumed data in order to create added value over the resources present in the data space, for example to harmonise different datasets or merge the content of various sources.

Once triggered, the workflow executes each defined step in order, processing selected data sets and delivering outputs to user-defined destinations according to the configured logic. The selection and configuration of processing services to be included in each workflow remain the responsibility of the individual _Participant_, based on their specific use case and intended outcomes. To support this responsibility, the constraints and limitations of each service will be clearly communicated, so that End-Users understand the scope, assumptions and risks associated with incorrect usage. These services, outside the scope of this supporting activity, may consist of components or applications available through the application catalogue.

The data orchestration capability in Simpl-Open is based on a two-layered model:

- **Service**: a single, self-contained unit of work performing a specific function such as data transformation or communication with an external service. Services are modular, reusable and independently testable components that can be orchestrated as part of a larger process.
- **Workflow**: a structured sequence of services executed in a defined order to achieve a specific business or data processing goal. It defines the orchestration logic, including service dependencies, execution conditions and data flow, and coordinates multiple services into a cohesive pipeline. A workflow receives input sources, mainly data sets; its execution is initiated by a triggering mechanism.

The scheduling possibilities of a workflow in the orchestration platform are:

- **During consumption of target data**: after the consumption requested by the _Consumer_, the workflow is triggered with the dataset as it exists in the source at the exact time of the request; after processing, the new data set is stored on the _Provider_ side and shared. The consumed dataset is constrained by the _Provider_'s update frequency and freshness policies: it may not include changes made after the request, it may reflect only the latest snapshot available according to the refresh cycle, and continuous updates are not guaranteed.
- **Source data change**: the _Provider_ sets a trigger that creates an event when a data set is modified; the triggered workflow executes and the new data set is stored on the _Provider_ side.
- **Time schedule**: the workflow runs on a predefined schedule, for instance once per day at 3 am.
- **Manual trigger**: the workflow is triggered manually from the UI.

This supporting activity covers the following main steps:

- **Define a workflow**: initial definition of the workflow and associated services.
- **Update a workflow**: update of existing workflows.
- **Delete a workflow**: deletion of existing workflows.
- **Execute a workflow**: execution of the defined workflow.
- **Monitor a workflow**: verification of execution status, access to real-time or historical logs, identification of errors or bottlenecks.
- **Define Distribution Model**: definition and configuration of the distribution model.

## Actors

The actor involved is the _Participant_, which can be:

- _Consumer_
- _Provider_

## Assumptions

- Simpl-Open will not inspect or validate the internal business logic configured by the _Participants_ within their workflows.
- The services that a _Participant_ can use are either built into Simpl-Open, defined by the _Participant_ itself, or selected in the application catalogue.

## Prerequisites

- **Participant onboarded**: the _Participant_ has successfully completed the onboarding business process (BP03A) before they can trigger the orchestration.
- **End-User authentication and authorisation**: the End-User is authenticated and possesses the necessary roles and permissions to execute the process steps (BP03B).

![SA01 figure 1](media/sa01-figure-1.png)
*SA01 figure 1 - detailed supporting activity diagram (source page, 23 July 2026 revision)*

## Process steps

### Trigger - data orchestration

The _Participant_ initiates the orchestration process. It is triggered by an End-User who intends to define a new workflow, or to manage, execute or monitor an existing one. This step is the entry point to the orchestration lifecycle.

### SA01.01 Create a workflow

The _Participant_ initiates the creation of a new workflow: defines the logical sequence of services, selects the input sources, configures the triggering mechanism and specifies the expected outputs. Once all parameters are set, the workflow is available for execution.

### SA01.02 Update a workflow

The _Participant_ selects an existing workflow and modifies its configuration to meet new requirements: changing the service sequence, updating data sources or outputs, adjusting the logic, or modifying the trigger. After applying the changes, the updated workflow replaces the previous version. A versioning system tracks each modification, allowing rollback to previous states and maintaining an auditable history of changes.

### SA01.03 Delete a workflow

The _Participant_ identifies a workflow that is no longer needed and deletes it. If the workflow has no active dependencies it is deleted: it is no longer available for execution and its definition is removed, while past logs and history are retained for auditability and traceability. If there are dependencies, deletion is prevented and the _Participant_ is notified of them.

### SA01.04 Execute a workflow

The _Participant_ triggers the execution of a workflow, either manually or as per the trigger defined in the workflow. The workflow runs according to its defined logic. If any of the included services need extra information (such as choosing a file or entering a parameter), the _Participant_ may be asked to provide it before execution begins. Execution results for each step are logged and made available for monitoring.

If a workflow is deleted but still referenced (for example triggered upon dataset consumption), an error is thrown because the workflow cannot be found. No data is disclosed and the transfer does not occur; an error is returned to the _Consumer_ and/or _Provider_, so that the middleware remains robust.

### SA01.05 Monitor a workflow execution

The _Participant_ can observe the execution status in real time or access historical records of past runs. Monitoring includes visual indicators of the current status (running, completed, failed) and detailed logs for each step or service. In the event of failures or bottlenecks, the End-User can inspect log traces to identify the root cause and take corrective action.

### SA01.06 Define Distribution Model

The _Participant_ defines the execution strategy for the workflow: the distribution model and the target computation cluster. This separation introduces an explicit binding between the logical workflow design and the distributed execution configuration. Once both logical and execution parameters are set, the workflow is available for execution.

## High-level requirements

| ID | Title | Issue ID | Canonical source |
|----|-------|----------|------------------|
| 1.1 | Participant consults their own data orchestration workflows. | SIMPL-19288 | [11-…](https://simpl-programme.ec.europa.eu/book-page/11-participant-consults-their-own-data-orchestration-workflows) |
| 1.2 | Participant creates a new data orchestration workflow. | SIMPL-19287 | [12-…](https://simpl-programme.ec.europa.eu/book-page/12-participant-creates-new-data-orchestration-workflow) |
| 1.3 | Participant creates a new version of a data orchestration workflow. | SIMPL-19289 | [13-…](https://simpl-programme.ec.europa.eu/book-page/13-participant-creates-new-version-data-orchestration-workflow) |
| 1.4 | Participant deletes a data orchestration workflow. | SIMPL-19290 | [14-…](https://simpl-programme.ec.europa.eu/book-page/14-participant-deletes-data-orchestration-workflow) |
| 1.5 | Participant executes a data orchestration workflow. | SIMPL-19291 | [15-…](https://simpl-programme.ec.europa.eu/book-page/15-participant-executes-data-orchestration-workflow) |
| 1.6 | Participant executes workflow on saved distribution configuration. | SIMPL-30560 | [16-…](https://simpl-programme.ec.europa.eu/book-page/16-participant-executes-workflow-saved-distribution-configuration) |
| 1.7 | Participant monitors and accesses data orchestration workflow execution logs. | SIMPL-19292 | [17-…](https://simpl-programme.ec.europa.eu/book-page/17-participant-monitors-and-accesses-data-orchestration-workflow-execution-logs) |
| 1.8 | Participant defines used distribution model. | SIMPL-30520 | [18-…](https://simpl-programme.ec.europa.eu/book-page/18-participant-defines-used-distribution-model) |

> **Note on numbering:** the source site uses bare `1.x` IDs (and `1x-…` slugs) for these HLRs, not `SA01.x`.
>
> **Renumbered on the source site (27 August 2026).** 1.6 "Participant executes workflow on saved distribution configuration" is new and took the number of the monitoring requirement, which moved to 1.7; 1.8 "Participant defines used distribution model" is new with six detailed requirements. References to SA01 1.6 made before September 2026 point at what is now 1.7.
>
> **Status at time of capture (15 September 2026):** every high-level and detailed requirement listed here carries status *Proposed* on the source site.

### Detailed requirements

- [1.1 - Participant consults their own data orchestration workflows](sa11-participant-consults-their-own-data-orchestration-workflows.md)
- [1.2 - Participant creates a new data orchestration workflow](sa12-participant-creates-new-data-orchestration-workflow.md)
- [1.3 - Participant creates a new version of a data orchestration workflow](sa13-participant-creates-new-version-data-orchestration-workflow.md)
- [1.4 - Participant deletes a data orchestration workflow](sa14-participant-deletes-data-orchestration-workflow.md)
- [1.5 - Participant executes a data orchestration workflow](sa15-participant-executes-data-orchestration-workflow.md)
- [1.6 - Participant executes workflow on saved distribution configuration](sa16-participant-executes-workflow-saved-distribution-configuration.md)
- [1.7 - Participant monitors and accesses data orchestration workflow execution logs](sa17-participant-monitors-and-accesses-data-orchestration-workflow-execution-logs.md)
- [1.8 - Participant defines used distribution model](sa18-participant-defines-used-distribution-model.md)

## Outcomes

- **Workflow created, updated or deleted**: the _Participant_ has completed the operation of creation, update or deletion of a workflow.
- **Workflow executed**: the _Participant_ executed the workflow, successfully or not.
- **Workflow monitored**: the _Participant_ has monitored the workflow by accessing the relevant logs and status information.
