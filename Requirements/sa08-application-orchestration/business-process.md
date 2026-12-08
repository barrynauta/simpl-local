<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / SA08 - Application orchestration used by a Participant
</div>

# SA08 - Application orchestration used by a Participant

> **Requirements:** [SA08 requirements](README.md): the L0 item, its L1 requirements and the full tree.


## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/sa08-application-orchestration-used-participant](https://simpl-programme.ec.europa.eu/book-page/sa08-application-orchestration-used-participant)

## Overview

This supporting activity enables _Providers_ to design, execute, and monitor application orchestration workflows. These workflows coordinate a sequence of steps, allowing _Participants_ to automate the generation and delivery of information required for application sharing in a structured way.

It is important to know that the purpose of these workflows is not to perform the actual deployment of applications, but to provide _Consumers_ with the necessary instructions or credentials to complete the deployment or access process. Depending on the application consumption scenario, workflows generate credentials and connection details for code transfer, provide access information for Application-as-a-Service, or deliver structured deployment instructions for applications intended to run on Consumer-managed infrastructure. Once triggered, in fact, the workflow executes each defined step in order to deliver outputs such as deployment instructions, credentials, or configuration details according to the logic defined and configured by the _Provider_ when publishing the application on the catalogue.

The application orchestration capability in Simpl-Open is based on a two-layered model:

- **Service:** A service represents a single, self-contained unit of work. It performs a specific function within the orchestration process. Services are designed to be modular and independent components that can be combined to form a complete workflow.
- **Workflow:** A workflow is a structured sequence of services executed in a defined order to achieve a specific goal related to deliver application deployment/usage instructions to the _Consumer_. A workflow receives input configurations and its execution is initiated by a triggering mechanism, which in this case occurs when an application resource is consumed.

**Similarity between SA08 and SA01**

- SA08 and SA01 share the same orchestration model/engine and the same user experience for defining, updating, and executing workflows.

**What is the difference between SA08 and SA01**

- The difference lies in their scope: SA01 concerns workflows applied to data, while SA08 concerns workflows applied to applications.
- SA08 manages workflow that is triggered during application consumption, while SA01 covers workflow logic related to data activities.
- SA08 handles outputs that are specific to application sharing (e.g., sending or generating instructions or access details), whereas SA01 handles outputs related to data processing.

**Why SA08 is needed for the application**

- SA08 is therefore required to support the automation of the information that _Providers_ must deliver to enable application consumption.
- The _Provider_ may optionally create and link a workflow to an application resource to automate the delivery of information to the _Consumer_ at the consumption phase; if no workflow is linked to the application resource, the _Provider_ must manually generate the access information and send it to the _Consumer_ (e.g., via email).
- Keeping SA08 separate ensures a clear separation of responsibilities between application-related workflows and data-related workflows.

**What information must the Provider deliver to the Consumer**

- It depends on the consumption scenario.
- When the application requires deployment on the _Consumer's_ environment, the _Provider_ must send the deployment instructions that the _Consumer_ will use with their application deployer (standard steps, pre-build workflow to do that provided by Simpl-Open as specified below).
- When the application requires code transfer, the _Provider_ must send the URL and the credentials needed to access the code (for example, to perform a pull from a repository).
- When the application is delivered as a service, the _Provider_ must send the URL and the credentials required to access the service.

The orchestration logic (so a workflow) is shared across applications that follow the same sharing flow (e.g. in the application deployment scenario), while differing in their configuration parameters. For example, the orchestration logic is the same for all applications that need to send deployment instructions to the application deployer. The workflow steps do not change: they always prepare secrets, variables, playbooks and send them through the deployer's APIs. What changes across applications is only the content of these elements (the actual secrets, variable values, and playbook details). This content can be customised through the workflow configuration, which is provided by the Application _Provider_ during publication of the resource description. The following figure shows the standard steps defined in the predefined workflow provided by Simpl-Open for sending deployment instructions to the application deployer.

![SA08 figure 1](media/sa08-figure-1.png)
*SA08 figure 1 - standard steps of the predefined workflow for sending deployment instructions*

This workflow includes several predefined steps in order to send instructions for the deployments, such as:

1. **Generate and send access details to the repository:** The workflow creates the access credentials and sends the link and login details to the _Consumer_ so that they can retrieve the application. In this context, the repository does not necessarily expose the application's source code. _Providers_ can choose how the application is packaged (e.g., as executables or deployment scripts) so _Consumers_ only access what the _Provider_ intends to share.
2. **Prepare and send template variables:** A set of basic configuration values is prepared and shared.
3. **Prepare and send template secrets:** The workflow also provides placeholder information for sensitive values (such as passwords or tokens). Unlike the secret in Step 1, this secret is application-specific and is known only by the _Consumer_.
4. **Send inventory template:** A general structure describing how to organise the target environment is shared. The _Consumer_ will complete it with the real servers and systems used in their infrastructure.
5. **Send playbook:** The deployment instructions are delivered to the _Consumer_. These instructions describe the steps needed to install the application.

Since the _Provider_ cannot know the _Consumer's_ infrastructure details or specific configuration choices, several configurations are intentionally delivered as templates. The final configuration and the execution of the deployment process are therefore the full responsibility of the _Consumer_, as remarked in [BP09B - Consumer consumes an application resource from a Provider](https://simpl-programme.ec.europa.eu/book-page/bp09b-consumer-receives-data-processing-service-data-resource-application). In addition to this workflow, as previously mentioned, the _Provider_ may also define their own custom workflow (similar to what happens for data) to manage their App-sharing process. This is particularly relevant in Consumption Scenarios 1 and 4, where the user can configure a workflow that automatically generates the credentials to be provided to the _Consumer_. For this, Simpl-Open will also make available tools and comprehensive documentation describing how to create, update and delete a workflow autonomously. Simpl-Open will also provide a starting template that _Providers_ can use as a guide for creating the workflow.

This supporting activity covers the following main steps:

- **Define a workflow:** Initial definition of the workflow and associated services.
- **Update a workflow:** Update of existing workflows.
- **Delete a workflow:** Deletion of existing workflows.
- **Configure a workflow:** Configuration of the defined workflow.
- **Execute a workflow:** Execution of the defined workflow.
- **Monitor a workflow:** Verification of execution status, access to real-time or historical logs, and identification of errors or bottlenecks.

## Actors

The actor involved in this business process is referred to as the _Participant_, and can correspond to:

- _Provider_

_Consumer_ is not included as an actor in this SA because they do not take part in defining or maintaining the workflow itself. The workflow is executed during the application consumption process, but its design and configuration are entirely managed by the _Provider_. The _Consumer's_ interactions occur only after the workflow execution (out of scope of SA08), and those actions are addressed in BP09BX rather than in this supporting activity.

## Assumptions

- Simpl-Open will provide a code repository template that _Providers_ can use to create their own workflow in order to support Scenario 1 and 4 of Application Consumption.
- Simpl-Open will provide a ready-to-use pre-build workflow in the _Provider's_ orchestration platform to support Scenario 3 of Application Consumption.
- Simpl-Open will not inspect or validate the internal business logic configured by the _Participants_ within their workflows.
- The services that a _Participant_ can use are either built-in Simpl-Open or defined by the _Participant_ itself.

## Prerequisites

- **Template workflow available as code repository to the Participant** - a workflow template is provided by Simpl-Open as a code repository. It serves as a starting point for developing a new workflow; the _Participant_ uses it during the "Create a Workflow" step to implement their own logic.
- **Predefined workflow available in the orchestration platform** - a pre-build workflow is provided in the _Participant's_ orchestration platform. Unlike the template, this workflow is already implemented and can be selected and configured (with input parameters) when the _Provider_ configures a workflow to be executed during the application consumption phase in Scenario 3.
- **Participant onboarded** - the _Participant_ should have successfully completed the onboarding business process (BP03A) before they can trigger the orchestration.
- **End-User authentication and authorisation** - the End-User must be authenticated and possess the necessary roles and permissions to execute the process steps (BP03B).

![SA08 figure 2](media/sa08-figure-2.png)
*SA08 figure 2 - detailed supporting activity diagram*

## Process steps

### Trigger - application orchestration

The _Participant_ initiates the orchestration process. It is triggered by an _End-User_ who intends to define a new workflow, manage, execute or monitor an existing one. This step acts as the entry point to the orchestration lifecycle. This process follows the same approach already used for data orchestration workflow ([SA01 - Data orchestration used by a Participant](../sa01-data-orchestration/business-process.md)). The _Provider_ defines, adjusts, or removes what is needed. This ensures a consistent and familiar way of working for the _End-User_, aligned with the model already in place.

### SA08.01 Create a workflow

The _Provider_ initiates the creation of a new workflow. They define the logical sequence of services, specify the type of outputs to be delivered (such as credentials, connection details, or deployment instructions), and configure the triggering mechanism. Once all parameters are set, the workflow is available for execution. The expected outputs of the workflows are scenario-dependent: in Scenario 1 (Code transfer), the workflow must deliver the credentials, connection details, and any information needed to transfer the application code. In Scenario 3 (Deployment on external, local, or cloud infrastructure), the workflow must provide the playbooks and deployment instructions required for the target environment. In Scenario 4 (Access to Application-as-a-Service), the workflow must provide the credentials and service access details needed by the _Consumer_.

### SA08.02 Update a workflow

The _Provider_ selects an existing workflow and modifies its configuration to meet new requirements. This may include changing the service sequence, updating output details, or adjusting the logic. After applying the changes, the updated workflow replaces the previous version. A versioning system ensures that each modification is tracked, allowing rollback to previous states and maintaining an auditable history of changes.

### SA08.03 Delete a workflow

The _Provider_ identifies a workflow that is no longer needed and deletes it from the system. If the workflow has no active dependencies, it is deleted: the workflow will no longer be available for future execution, and its definition will be removed, while past logs and history are retained for auditability and traceability. If there are any dependencies, deletion is prevented, and the _Participant_ is notified of the existing dependencies.

### SA08.04 Configure a workflow to be triggered on application consumption phase

The _Provider_ configures a workflow. This configuration is typically provided when linking a workflow to a specific application resource description and provides parameters specific for that application resource. Once associated, the workflow becomes part of the application's sharing logic and can automatically deliver the information required by the _Consumer_, such as connection details, deployment instructions or service access information, depending on the selected consumption scenario. If no workflow is linked, the _Provider_ must manually perform all supporting actions when the application is consumed.

### SA08.05 Execute a workflow

The _Provider_ triggers the execution of a workflow when an application resource is consumed. The workflow runs according to its defined logic and configurations and delivers the expected outputs, such as deployment instructions or access credentials. Execution results for each step are logged and made available for monitoring. If a workflow is deleted but still referenced (e.g., linked to an application consumption event), an error will be thrown because the workflow cannot be found. In such cases, no information will be disclosed, and the process will not occur, but an error will be returned to the _Provider_.

### SA08.06 Monitor a workflow execution

The _Provider_ can observe the execution status in real time or access historical records of past runs. The monitoring functionality includes visual indicators of the current status (e.g., running, completed, failed) and detailed logs for each step or service. In the event of failures or bottlenecks, the End-User can inspect log traces to identify the root cause and take corrective action.

## High-level requirements

| ID | Title | Issue ID | Canonical source |
|----|-------|----------|------------------|
| 8.1 | A Provider manages application workflows throughout their lifecycle. | SIMPL-25628 | [81-…](https://simpl-programme.ec.europa.eu/book-page/81-provider-manages-application-workflows-throughout-their-lifecycle) |
| 8.2 | A Provider creates a new version of an application workflow. | SIMPL-25629 | [82-…](https://simpl-programme.ec.europa.eu/book-page/82-provider-creates-new-version-application-workflow) |
| 8.3 | A Provider deletes an application workflow. | SIMPL-25630 | [83-…](https://simpl-programme.ec.europa.eu/book-page/83-provider-deletes-application-workflow) |
| 8.4 | A Provider configures an application workflow to be triggered on application consumption. | SIMPL-25631 | [84-…](https://simpl-programme.ec.europa.eu/book-page/84-provider-configures-application-workflow-be-triggered-application-consumption) |
| 8.5 | A Provider triggers workflow execution on application consumption. | SIMPL-25632 | [85-…](https://simpl-programme.ec.europa.eu/book-page/85-provider-triggers-workflow-execution-application-consumption) |
| 8.6 | A Provider monitors workflow execution and accesses execution logs. | SIMPL-25633 | [86-…](https://simpl-programme.ec.europa.eu/book-page/86-provider-monitors-workflow-execution-and-accesses-execution-logs) |

> **Note on numbering:** the source site uses bare `8.x` IDs (and `8x-…` slugs) for these HLRs, not `SA08.x`.

> **Status at time of capture (8 September 2026):** all SA08 high-level and detailed requirements carry status *Proposed* on the source site (Jira SIMPL-25628 to SIMPL-25642).

### Detailed requirements

- [8.1 - A Provider manages application workflows throughout their lifecycle](sa81-provider-manages-application-workflows-throughout-their-lifecycle.md)
- [8.2 - A Provider creates a new version of an application workflow](sa82-provider-creates-new-version-application-workflow.md)
- [8.3 - A Provider deletes an application workflow](sa83-provider-deletes-application-workflow.md)
- [8.4 - A Provider configures an application workflow to be triggered on application consumption](sa84-provider-configures-application-workflow-be-triggered-application-consumption.md)
- [8.5 - A Provider triggers workflow execution on application consumption](sa85-provider-triggers-workflow-execution-application-consumption.md)
- [8.6 - A Provider monitors workflow execution and accesses execution logs](sa86-provider-monitors-workflow-execution-and-accesses-execution-logs.md)

## Outcomes

- **Workflow created, updated, or deleted** - the _Participant_ has completed the operation of creation, update, or deletion of a workflow.
- **Workflow executed** - the _Participant_ executed the workflow. This can lead to a successful execution or a failing one.
- **Workflow monitored** - the _Participant_ has monitored the workflow by accessing the relevant logs and status information.

## Related

- [SA01 - Data orchestration used by a Participant](../sa01-data-orchestration/business-process.md) - same orchestration model and engine, applied to data instead of applications.
- [BP05B - Provider manages resource descriptions](../bp05b-provider-manages-resource-descriptions/business-process.md) - the workflow is linked and configured against an application resource description.
- [BP09B - Consumer consumes an application resource from a Provider](../bp09b-consume-application-resource/business-process.md) - the consumption process during which an SA08 workflow is triggered.
