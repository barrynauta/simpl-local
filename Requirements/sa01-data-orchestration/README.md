> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-16074
type: L0 Requirement
summary: "SA01 – Data orchestration used by a Participant"
status: Defined
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-19287, SIMPL-19288, SIMPL-19289, SIMPL-19290, SIMPL-19291, SIMPL-19292, SIMPL-30520, SIMPL-30560]
created: 2025-07-28
updated: 2026-12-01
-->

# SA01 – Data orchestration used by a Participant

> **Trace:** [Requirements](../README.md) › SA01 · SIMPL-16074 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md)

<!-- field: description -->
## Description

Link SA01: SA01 – Data orchestration used by a Participant - SIMPL - Confluence

---

<!-- field: linked_page -->
## SA01 – Data orchestration used by a Participant

##### Overview

This supporting activity enables _Providers_ and _Consumers_ to design, execute, and monitor traceable and repeatable data processing workflows, facilitating consistent and auditable data transformation activities within the data space. These workflows orchestrate a sequence of services, allowing _Participants_ to automate complex data operations in a structured and governed way. In the case of the _Provider_, the data orchestration capability can also be used for data preparation workflows that, for example, can include anonymisation, pseudonymisation, or data cleansing steps. In case of the _Consumer_, the functionality can be used to process already consumed data in order to create added value over the resources present in the data space, for example, harmonize different datasets, and merge the content of various sources. Once triggered, the workflow executes each defined step in order, processing selected data sets and delivering outputs to user-defined destinations according to the configured logic. The selection and configuration of processing services to be included in each workflow remain the responsibility of the individual _Participant_, based on their specific use case and intended outcomes. To support this responsibility, the constraints and limitations of each service will be clearly communicated, ensuring that _End-Users_ understand the scope, assumptions, and risks associated with incorrect usage. These services, outside the scope of this supporting activity, may consist of components or applications available through the application catalogue.

The data orchestration capability in Simpl-Open is based on a two-layered model:

- **Service**: A service represents a single, self-contained unit of work. It performs a specific function such as data transformation, or communication with an external service. Services are designed to be modular, reusable, and independently testable components that can be orchestrated as part of a larger process.

- **Workflow**: A workflow is a structured sequence of services that are executed in a defined order to achieve a specific business or data processing goal. It defines the orchestration logic, including service dependencies, execution conditions, and data flow. Workflows enable the automation of complex processes by coordinating multiple services into a cohesive pipeline. A workflow receives inputs sources. that will be mainly data sets. The execution of the workflow is initiated by a triggering mechanism.

The scheduling possibilities of a workflow in the orchestration platform that are depicted in the diagram are:

    - **During consumption of target data**: This means that after the consumption requested by the _Consumer_, the workflow will be triggered by passing the dataset that is present in the source at the moment of the consumption request. This means explicitly that the workflow will use the dataset as it exists in the source at the exact time of the request. The triggered workflow will be executed and, after the processing is over and the new data set is stored on the _Provider_ side, it will be shared. It is important to note that the consumed dataset is constrained by the Provider’s update frequency and freshness policies:

        - It may not include changes made to the source after the request was issued

        - It may reflect only the latest snapshot made available according to the Provider’s refresh cycle

        - Continuous updates are not guaranteed

    - **Source data change**: This means that the _Provider_ can set a trigger that creates an event when a data set is modified, and this will trigger the workflow execution. The triggered workflow will be executed, and after the processing is over, the new data set is stored on the _Provider_ side.
    - **Time schedule:** The workflow runs on a predefined schedule, for instance, once per day at [3.am](http://3.am)
    - **Manual trigger:** The workflow is triggered manually from the UI.

This supporting activity covers the following main steps:

- **Define a workflow**: Initial definition of the workflow and associated services.

- **Update a workflow**: Update of existing workflows.

- **Delete a workflow**: Deletion of existing workflows.
- **Execute a workflow**: Execution of the defined workflow.

- **Monitor a workflow**: Verification of execution status, access to real-time or historical logs, and identification of errors or bottlenecks.

- **Define Distribution Model**: Define and configure the distribution model

##### Actors

The actor involved in this business process is referred to as the _Participant_, and can corresponds to:

- _Consumer_
- _Provider_

##### Assumptions

The following assumptions are made:

- Simpl-Open will not inspect or validate the internal business logic configured by the _Participants_ within their workflows.
- The services that a _Participant_ can use are either built-in Simpl-Open, defined by the _Participant_ itself or selected in the application catalogue

##### Prerequisites

The following prerequisites must be fulfilled:

- **Participant onboarded:** The _Participant_ should have successfully completed the onboarding business process (Business Process 3A) before they can trigger the orchestration.
- **End-User authentication and authorisation:** The _End-User_ must be authenticated and possess the necessary roles and permissions to execute the process steps (Business Process 3B).

##### Details

The following shows the detailed supporting activity diagram and gives the step descriptions.

![image-2026-7-23_9-6-35](media/SA01__image-2026-7-23_9-6-35.png)

**Trigger Data Orchestration**

The _Participant_ initiates the orchestration process. It is triggered by a _End-User_ who intends to define a new workflow, manage, execute or monitor an existing one. This step acts as the entry point to the orchestration lifecycle.

**SA01.01 Create a workflow**

The _Participant_ initiates the creation of a new workflow. They define the logical sequence of services, select the input sources, configure the triggering mechanism, and specify the expected outputs. Once all parameters are set, the workflow is available for execution.

**SA01.02 Update a workflow**

The _Participant_ selects an existing workflow and modifies its configuration to meet new requirements. This may include changing the service sequence, updating data sources or outputs, adjusting the logic, or modifying the trigger. After applying the changes, the updated workflow replaces the previous version. A versioning system ensures that each modification is tracked, allowing rollback to previous states and maintaining an auditable history of changes.

**SA01.03 Delete a workflow**

The _Participant_ identifies a workflow that is no longer needed and deletes it from the system. If the workflow has no active dependencies, it is deleted: the workflow will no longer be available for future execution, and its definition will be removed, while past logs and history are retained for audibility and traceability. If there are any dependencies, deletion is prevented, and the Participant is notified of the existing dependencies.

**SA01.06 Define Distribution Model**

The _Participant_ defines the execution strategy for that workflow: distribution model and target computation cluster. This separation introduces an explicit binding between logical workflow design and distributed execution configuration. Once both logical and execution parameters are set, the workflow is available for execution.

**SA01.04 Execute a workflow**

The _Participant_ triggers the execution of a workflow, either manually or as per trigger in the workflow. The workflow runs according to its defined logic. If any of the services included in the workflow need extra information (such as choosing a file or entering a parameter), the _Participant_ may be asked to provide it before the execution begins. Execution results for each step are logged and made available for monitoring. If a workflow is deleted but still referenced (e.g., triggered upon dataset consumption), an error will be thrown because the workflow cannot be found. In such cases, no data will be disclosed and the transfer will not occur, but an error will be returned to the consumer and/or provider. This ensures that the middleware remains robust.

**SA01.05 Monitor a workflow execution**

The _Participant_ can observe the execution status in real time or access historical records of past runs. The monitoring functionality includes visual indicators of the current status (e.g., running, completed, failed), detailed logs for each step or service. In the event of failures or bottlenecks, the _End-User_ can inspect log traces to identify the root cause and take corrective action.

**Outcomes**

- **Workflow created, updated, or deleted:** The _Participant_ has completed the operation of creation, update, or deletion of a workflow.
- **Workflow executed:** The _Participant_ executed the workflow. This can lead to a successful execution or a failing one.
- **Workflow monitored:** The _Participant_ has monitored the workflow by accessing the relevant logs and status information.

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-19287 - Participant creates a new data orchestration workflow](L1-SIMPL-19287/README.md) (L1 Requirement)
- 🔗 [SIMPL-19288 - Participant consults their own data orchestration workflows](L1-SIMPL-19288/README.md) (L1 Requirement)
- 🔗 [SIMPL-19289 - Participant creates a new version of a data orchestration workflow](L1-SIMPL-19289/README.md) (L1 Requirement)
- 🔗 [SIMPL-19290 - Participant deletes a data orchestration workflow](L1-SIMPL-19290/README.md) (L1 Requirement)
- 🔗 [SIMPL-19291 - Participant executes a data orchestration workflow](L1-SIMPL-19291/README.md) (L1 Requirement)
- 🔗 [SIMPL-19292 - Participant monitors and accesses data orchestration workflow execution logs](L1-SIMPL-19292/README.md) (L1 Requirement)
- 🔗 [SIMPL-30520 - Participant defines used distribution model](L1-SIMPL-30520/README.md) (L1 Requirement)
- 🔗 [SIMPL-30560 - Participant executes workflow on saved distribution configuration](L1-SIMPL-30560/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-16074, which stands for the business process. Under it are 8 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **65 items:** 1 L0, 8 L1, 18 L2, 23 Epic, 15 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-19287](L1-SIMPL-19287/README.md) | Participant creates a new data orchestration workflow | 2 |
| [SIMPL-19288](L1-SIMPL-19288/README.md) | Participant consults their own data orchestration workflows | 4 |
| [SIMPL-19289](L1-SIMPL-19289/README.md) | Participant creates a new version of a data orchestration workflow | 2 |
| [SIMPL-19290](L1-SIMPL-19290/README.md) | Participant deletes a data orchestration workflow | 4 |
| [SIMPL-19291](L1-SIMPL-19291/README.md) | Participant executes a data orchestration workflow | 19 |
| [SIMPL-19292](L1-SIMPL-19292/README.md) | Participant monitors and accesses data orchestration workflow execution logs | 6 |
| [SIMPL-30520](L1-SIMPL-30520/README.md) | Participant defines used distribution model | 16 |
| [SIMPL-30560](L1-SIMPL-30560/README.md) | Participant executes workflow on saved distribution configuration | 3 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-16074</a> <b>L0</b> · SA01 – Data orchestration used by a Participant</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19287/README.md">SIMPL-19287</a> <b>L1</b> · Participant creates a new data orchestration workflow</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19287/L2-SIMPL-19311/README.md">SIMPL-19311</a> <b>L2</b> · Participant creates a new data orchestration workflow</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19287/L2-SIMPL-19311/Epic-SIMPL-19323/README.md">SIMPL-19323</a> <b>Epic</b> · A Participant defines a new data orchestration workflow</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19288/README.md">SIMPL-19288</a> <b>L1</b> · Participant consults their own data orchestration workflows</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19288/L2-SIMPL-19312/README.md">SIMPL-19312</a> <b>L2</b> · Participant consults an overview of their own data orchestration workflows</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19288/L2-SIMPL-19312/Epic-SIMPL-19328/README.md">SIMPL-19328</a> <b>Epic</b> · A Participant gets the list of existing data orchestration workflows</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19288/L2-SIMPL-19313/README.md">SIMPL-19313</a> <b>L2</b> · Participant consults the details of a data orchestration workflow</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19288/L2-SIMPL-19313/Epic-SIMPL-19329/README.md">SIMPL-19329</a> <b>Epic</b> · A Participant gets details of the existing data orchestration workflow</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19289/README.md">SIMPL-19289</a> <b>L1</b> · Participant creates a new version of a data orchestration workflow</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19289/L2-SIMPL-19315/README.md">SIMPL-19315</a> <b>L2</b> · Participant creates a new version of a data orchestration workflow</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19289/L2-SIMPL-19315/Epic-SIMPL-19330/README.md">SIMPL-19330</a> <b>Epic</b> · A Participant updates the data orchestration workflow</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19290/README.md">SIMPL-19290</a> <b>L1</b> · Participant deletes a data orchestration workflow</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19290/L2-SIMPL-19317/README.md">SIMPL-19317</a> <b>L2</b> · Participant deletes a data orchestration workflow</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19290/L2-SIMPL-19317/Epic-SIMPL-19332/README.md">SIMPL-19332</a> <b>Epic</b> · A Participant deletes a data orchestration workflow that is not referenced by any published dataset</div>
<details>
<summary><a href="L1-SIMPL-19290/L2-SIMPL-19317/Epic-SIMPL-19333/README.md">SIMPL-19333</a> <b>Epic</b> · A Participant is prevented from deleting a data orchestration workflow with dependent datasets</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19290/L2-SIMPL-19317/Epic-SIMPL-19333/Story-SIMPL-23647/README.md">SIMPL-23647</a> <b>User story</b> · Check Whether a Workflow Has Associated Resource Descriptions · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19291/README.md">SIMPL-19291</a> <b>L1</b> · Participant executes a data orchestration workflow</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19291/L2-SIMPL-1620/README.md">SIMPL-1620</a> <b>L2</b> · Participant tracks data lineage for processed datasets</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19291/L2-SIMPL-1620/Epic-SIMPL-2068/README.md">SIMPL-2068</a> <b>Epic</b> · Participant captures dataset lineage for processed datasets</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-1620/Epic-SIMPL-2068/Story-SIMPL-25746/README.md">SIMPL-25746</a> <b>User story</b> · Provider configures lineage metadata at job and service level · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-1620/Epic-SIMPL-2068/Story-SIMPL-25747/README.md">SIMPL-25747</a> <b>User story</b> · Participant captures lineage within workflows · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-1620/Epic-SIMPL-2068/Story-SIMPL-27497/README.md">SIMPL-27497</a> <b>User story</b> · Provider generates PROV-O lineage report for processed datasets · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19291/L2-SIMPL-19318/README.md">SIMPL-19318</a> <b>L2</b> · Participant manually executes a data orchestration workflow</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-19318/Epic-SIMPL-19334/README.md">SIMPL-19334</a> <b>Epic</b> · A Participant manually starts the execution of a data orchestration workflow</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19291/L2-SIMPL-19319/README.md">SIMPL-19319</a> <b>L2</b> · Participant executes data orchestration workflows automatically based on events</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19291/L2-SIMPL-19319/Epic-SIMPL-19335/README.md">SIMPL-19335</a> <b>Epic</b> · A Participant automatically executes an event-triggered data orchestration workflow execution</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-19319/Epic-SIMPL-19335/Story-SIMPL-22926/README.md">SIMPL-22926</a> <b>User story</b> · API for Workflow and Default Config Retrieval · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19291/L2-SIMPL-19319/Epic-SIMPL-22371/README.md">SIMPL-22371</a> <b>Epic</b> · A Participant associates an event-triggered data orchestration workflow to a resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-19319/Epic-SIMPL-22371/Story-SIMPL-20783/README.md">SIMPL-20783</a> <b>User story</b> · API for Resource – Workflow Association and Configuration Validation · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-19319/Epic-SIMPL-22371/Story-SIMPL-23617/README.md">SIMPL-23617</a> <b>User story</b> · API for Workflow Execution and Execution Status · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-19319/Epic-SIMPL-22371/Story-SIMPL-24647/README.md">SIMPL-24647</a> <b>User story</b> · [BE] Integrate SD‑Tooling‑BE With AssetOrchestrator for Workflow Association · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-19319/Epic-SIMPL-22371/Story-SIMPL-24652/README.md">SIMPL-24652</a> <b>User story</b> · [UI] Retrieve Available Workflows and Render Workflow‑Enabled Template (Data Orchestration) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-19319/Epic-SIMPL-22371/Story-SIMPL-26071/README.md">SIMPL-26071</a> <b>User story</b> · [UI] Retrieve workflow default from Asset Orchestrator (Data Orchestration) · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-19319/Epic-SIMPL-22371/Story-SIMPL-26909/README.md">SIMPL-26909</a> <b>User story</b> · [UI] Expose app sharing method templates with workflow configuration support (App Orchestration) · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19291/L2-SIMPL-19320/README.md">SIMPL-19320</a> <b>L2</b> · Participant executes data orchestration workflows automatically based on time</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19291/L2-SIMPL-19320/Epic-SIMPL-19336/README.md">SIMPL-19336</a> <b>Epic</b> · Simpl-Open automatically executes a time-triggered data orchestration workflow</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19292/README.md">SIMPL-19292</a> <b>L1</b> · Participant monitors and accesses data orchestration workflow execution logs</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-19292/L2-SIMPL-19321/README.md">SIMPL-19321</a> <b>L2</b> · Participant captures data orchestration workflow execution logs</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19292/L2-SIMPL-19321/Epic-SIMPL-19337/README.md">SIMPL-19337</a> <b>Epic</b> · A Participant captures data orchestration workflow execution logs</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-19292/L2-SIMPL-19322/README.md">SIMPL-19322</a> <b>L2</b> · Participant monitors a data orchestration workflow</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19292/L2-SIMPL-19322/Epic-SIMPL-19338/README.md">SIMPL-19338</a> <b>Epic</b> · A Participant views data orchestration workflow logs</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19292/L2-SIMPL-19322/Epic-SIMPL-19339/README.md">SIMPL-19339</a> <b>Epic</b> · A Participant views the status indicator of a data orchestration workflow</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-19292/L2-SIMPL-19322/Epic-SIMPL-19340/README.md">SIMPL-19340</a> <b>Epic</b> · A Participant views historical data orchestration workflow logs</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30520/README.md">SIMPL-30520</a> <b>L1</b> · Participant defines used distribution model</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-30520/L2-SIMPL-30521/README.md">SIMPL-30521</a> <b>L2</b> · Participant configures the distributed execution</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-30520/L2-SIMPL-30521/Epic-SIMPL-30522/README.md">SIMPL-30522</a> <b>Epic</b> · A Participant configures the execution target used for distributed workflow runs</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30520/L2-SIMPL-30521/Epic-SIMPL-30522/Story-SIMPL-30451/README.md">SIMPL-30451</a> <b>User story</b> · A Participant configures the execution target used for distributed workflow runs · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30520/L2-SIMPL-30523/README.md">SIMPL-30523</a> <b>L2</b> · Participant defines workflow distribution model</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-30520/L2-SIMPL-30523/Epic-SIMPL-30524/README.md">SIMPL-30524</a> <b>Epic</b> · A Participant defines the workflow distribution model of a data orchestration workflow</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30520/L2-SIMPL-30523/Epic-SIMPL-30524/Story-SIMPL-30788/README.md">SIMPL-30788</a> <b>User story</b> · A Participant defines the workflow distribution model of a data orchestration workflow · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30520/L2-SIMPL-30525/README.md">SIMPL-30525</a> <b>L2</b> · Participant defines service distribution model</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-30520/L2-SIMPL-30525/Epic-SIMPL-30526/README.md">SIMPL-30526</a> <b>Epic</b> · A Participant defines the service distribution model of a data orchestration workflow</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30520/L2-SIMPL-30525/Epic-SIMPL-30526/Story-SIMPL-30789/README.md">SIMPL-30789</a> <b>User story</b> · A Participant defines the service distribution model of a data orchestration workflow · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30520/L2-SIMPL-30527/README.md">SIMPL-30527</a> <b>L2</b> · Participant defines sub-service distribution model</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30520/L2-SIMPL-30527/Epic-SIMPL-30528/README.md">SIMPL-30528</a> <b>Epic</b> · A Participant defines the sub-service distribution model of a data orchestration workflow</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30520/L2-SIMPL-30529/README.md">SIMPL-30529</a> <b>L2</b> · Participant defines used execution container cluster</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-30520/L2-SIMPL-30529/Epic-SIMPL-30530/README.md">SIMPL-30530</a> <b>Epic</b> · A Participant defines the execution container cluster of the distribution model of a data orchestration workflow</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30520/L2-SIMPL-30529/Epic-SIMPL-30530/Story-SIMPL-30787/README.md">SIMPL-30787</a> <b>User story</b> · A Participant defines the execution container cluster of the distribution model of a data orchestration workflow · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30520/L2-SIMPL-30531/README.md">SIMPL-30531</a> <b>L2</b> · Participant defines used sub-service distribution cluster</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30520/L2-SIMPL-30531/Epic-SIMPL-30532/README.md">SIMPL-30532</a> <b>Epic</b> · A Participant defines the distributed processing clusters of the sub-service distribution model of a data orchestration workflow</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-30560/README.md">SIMPL-30560</a> <b>L1</b> · Participant executes workflow on saved distribution configuration</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-30560/L2-SIMPL-30562/README.md">SIMPL-30562</a> <b>L2</b> · Participant executes workflow on saved distribution configuration with pre-dispatch validation</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30560/L2-SIMPL-30562/Epic-SIMPL-30563/README.md">SIMPL-30563</a> <b>Epic</b> · Simpl-Open executes a data orchestration workflow using the configured distribution model and execution cluster</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-30560/L2-SIMPL-30562/Epic-SIMPL-30564/README.md">SIMPL-30564</a> <b>Epic</b> · Simpl-Open enforces authorization before cluster selection or use</div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>

---

_Generated by `tools/build-requirements/build.py` from the foundations repositories `requirements` and `business-processes`. Manual changes here will be overwritten._
