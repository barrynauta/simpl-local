> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-10777
type: L0 Requirement
summary: BP12B - Single node logging & monitoring
status: In Progress
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-2881, SIMPL-2893, SIMPL-2918, SIMPL-2923, SIMPL-2932, SIMPL-2940, SIMPL-2953, SIMPL-3884, SIMPL-20061]
created: 2025-02-26
updated: 2026-12-06
-->

# BP12B - Single node logging & monitoring

> **Trace:** [Requirements](../README.md) › BP12B · SIMPL-10777 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md) · [Dynamic view](bp12b-dynamic-view.md)

<!-- field: description -->
## Description

Link BP12B: BP12B – Single node logging & monitoring - SIMPL - Confluence

---

<!-- field: linked_page -->
## BP12B – Single node logging & monitoring

##### Summary of changes

| Change ID | Change | Impact | Status |
| --- | --- | --- | --- |
| C1 | Replace &quot;BP12B.06 Collect and persist business logs&quot; by &quot;BP12B.06 Log business actions&quot; | • Overview: BP12B.06 changed • Detailed diagram: BP12B.06 changed | APPROVED |
| C2 | Following the review of R27: Specify that the logging of the consumption of an infrastructure resource is done based on infrastructure metrics | • Overview • Assumptions • Details (text) | APPROVED |
| C3 | Following the review of R26: Introduce a dedicated step for performing health checks | • Overview • Details (diagram) • Details (text) | APPROVED |

##### Overview

![BP12B - High level view - Single node logging &amp; monitoring](media/BP12B__High-level-view-Single-node-logging-amp-monitoring.bmp){width=536}

This business process covers the collection, standardisation, and persistence of logs and metrics, the monitoring of the Simpl-Agent, and the visualisation and reporting of data. The logs include gathering metrics like performance data, error logs, and usage statistics. Furthermore, visualisations and reports provide insights into system performance and user activities. This workflow is applicable to all the _Participants_, namely the _Consumers_, _Providers_ and the _Governance Authority_.

It includes the following main steps:

- **Log the consumption of an infrastructure resource:** During the consumption of an infrastructure resource, Simpl-Open agent captures infrastructure metrics that will be used for various reasons (billing, audit, policy enforcement, regulation compliance, etc.). This implies consumption logs are shared between both the Consumer and Provider of a usage contract, whether they are within the same data space or from a federated data space.
- **Log the consumption of a data or application resource:** During the consumption of a data or application resource, Simpl-Open agent captures technical logs that will be used for various reasons (billing, audit, policy enforcement, regulation compliance, etc.). This implies consumption logs are shared between both the Consumer and Provider of a usage contract, whether they are within the same data space or from a federated data space.
- **Log the usage of Simpl-Open agent components:** While they are running, the components of Simpl-Open agent generate both technical logs and business logs that will be used for the purposes of audit and troubleshooting.
- **Log the business actions**
- **Check the health of Simpl-Open agent components**
- **Generate alerts**: Alerts get generated when health checks fail or predefined thresholds are exceeded.
- **Generate reports:** Compile the logged data into reports to provide insights (e.g., system performance, user activities, and issues encountered).

##### Actors

The following actors are involved:

- _Governance Authority_
- _Provider_
- _Consumer_

In the diagrams, they will be described as _Participant_.

##### Assumptions

The following assumptions are made:

- The Simpl-Open agent is configured to capture infrastructure metrics that allow to follow the consumption of infrastructure resources.
- The Simpl-Open agent is configured to capture technical logs that allow to follow the consumption of data and application resources.
- The Simpl-Open agent is configured to capture technical logs that allow to follow the usage of the agent components.
- The Simpl-Open agent is configured to capture technical logs that allow to follow the infrastructure and service health.
- The Simpl-Open agent is configured to capture business logs for significant events or actions (related to steps within a business process or other functional use cases).
- A solution is in place to persist the technical and business logs.
- A solution is in place for monitoring, alerting and visualising of the technical and business logs.

##### Prerequisites

The prerequisites for this workflow are outlined below. These prerequisites must be met to enable the process to occur:

- **Data space is configured:** The _Governance Authority_ has configured the data space catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other vital components (Business Process 2).
- **Participant onboarded:** Before the _Participant_ can log & monitor its Simpl-Agent, they should have successfully completed the onboarding business process (Business Process 3A).

##### Details

The following shows the detailed business process diagram and gives the step descriptions.

![BP12B - Detailed Level - Single node logging &amp; monitoring](media/BP12B__Detailed-Level-Single-node-logging-amp-monitoring.bmp){width=652}

**Trigger single node logging & monitoring**

While using Simpl-Open, the agent of the _Participant_ initiates the single node logging & monitoring.

**BP12B.01 Log the consumption of a resource (infra/data/app)**

During the consumption of a (infrastructure/data/application) resource, Simpl-Open agent of the _Participant_ generates technical logs and infrastructure metrics that will be used for various reasons (billing, audit, policy enforcement, regulation compliance, infrastructure metrics, etc.).

This is generally done with a push-based mechanism, but can also be done with a pull-based mechanism for the purpose of monitoring infrastructure metrics.

**BP12B.02 Collect and persist infrastructure metrics and technical logs**

The Simpl-Open agent of the _Participant c_onverts the collected technical logs and infrastructure metrics into a consistent format to facilitate analysis and integration with other monitoring tools.

The collected and standardised technical logs and metrics are persisted in a durable, accessible location for future analysis and access.

**BP12B.03 Monitor consumption of a resource (infra/data/app)**

The _Participant m_onitors the consumption of resources through a dashboard to enforce policies and regulations compliance.

**BP12B.04 Monitor usage and health of Simpl-Open agent**

The _Participant m_onitors the Simpl-Open agent usage and health through a dashboard to ensure it is functioning correctly, tracking the usage, its performance, and any errors or warnings.

**BP12B.05 Log the usage of Simpl-Open agent components**

While they are running, the components of Simpl-Open agent of the _Participant_ generate both technical logs and business logs that will be used for the purposes of audit and troubleshooting.

The business logs are generated for pre-defined significant events or actions (related to steps within a business process or other functional use cases).

**BP12B.06 Log the business actions**

The Simpl-Open agent of the _Participant c_onverts the collected business logs into a consistent format to facilitate analysis and integration with other monitoring tools.

The collected and standardised business logs are persisted in a durable, accessible location for future analysis and access.

**BP12B.07 Monitor business actions**

The _Participant_ monitors the business actions through a dashboard.

**BP12B.08 Generate alerts**

The _Participant_ defines alerts and assigns target users to receive the alerts when they occur.

The Simpl-Open agent of the _Participant_ generates alerts when health checks fail or predefined thresholds are exceeded, and shared with the assigned target users.

**BP12B.09 Generate reports**

The _Participant_ defines and schedules reports based on the logged data to support monitoring and follow up. The Simpl-Open agent of the _Participant_ generates the pre-defined reports according to the schedule.

The _Participant_ defines and generates custom ad-hoc reports based the logged data to support the analysis and follow up of specific issues or analysis.

**BP12B.10 Check the health of Simpl-Open agent components**

The Participant performs a health check on the application components of their Simpl-Open agent which returns an "OK" or "NOK" answer.

This health check can be used in monitoring dashboards to display the result as a visual healthy/unhealthy indicator for a specific application component and to generate alerts.

**Outcomes**

- **Visualise and analyse alerts:** Alerts are shared with the assigned target users as they occur. Logs are stored in a consistent and accessible format, making them available for further investigation of the raised alerts.
- **Visualise and analyse reports:** Logs are stored in a consistent and accessible format for performing ad-hoc analysis supported by queries and aggregated views (e.g., table, diagrams, etc.) of the collected logs to identify patterns, trends, and anomalies (example of who is doing this: IT admin of the Simpl-Open agent).

Use cases and types of logs are described in details in the Obsolete - Logging, Monitoring & Reporting section of the Architecture Document:

**Error rendering macro 'excerpt-include'**

No link could be created for 'Obsolete - Logging, Monitoring & Reporting'.

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-2881 - A Consumer and Provider log the consumption of infrastructure resources](L1-SIMPL-2881/README.md) (L1 Requirement)
- 🔗 [SIMPL-2893 -  A Consumer and Provider log the consumption of data and application resources](L1-SIMPL-2893/README.md) (L1 Requirement)
- 🔗 [SIMPL-2918 - A Participant monitors their Simpl-Open agent usage, consumption of resources, and business actions](L1-SIMPL-2918/README.md) (L1 Requirement)
- 🔗 [SIMPL-2923 - A Participant checks the health of the application components of their Simpl-Open agent](L1-SIMPL-2923/README.md) (L1 Requirement)
- 🔗 [SIMPL-2932 - A Participant reports on their Simpl-Open agent usage, consumption of resources, and business actions](L1-SIMPL-2932/README.md) (L1 Requirement)
- 🔗 [SIMPL-2940 - A Participant logs the usage of Simpl-Open agent components](L1-SIMPL-2940/README.md) (L1 Requirement)
- 🔗 [SIMPL-2953 - A Participant logs business actions](L1-SIMPL-2953/README.md) (L1 Requirement)
- 🔗 [SIMPL-3884 - A Participant stores logs and metrics](L1-SIMPL-3884/README.md) (L1 Requirement)
- 🔗 [SIMPL-20061 - A Participant generates alerts on their Simpl-Open agent usage, consumption of resources, and business actions](L1-SIMPL-20061/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-10777, which stands for the business process. Under it are 9 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **133 items:** 1 L0, 9 L1, 21 L2, 48 Epic, 54 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-2881](L1-SIMPL-2881/README.md) | A Consumer and Provider log the consumption of infrastructure resources | 5 |
| [SIMPL-2893](L1-SIMPL-2893/README.md) |  A Consumer and Provider log the consumption of data and application resources | 10 |
| [SIMPL-2918](L1-SIMPL-2918/README.md) | A Participant monitors their Simpl-Open agent usage, consumption of resources, and business actions | 22 |
| [SIMPL-2923](L1-SIMPL-2923/README.md) | A Participant checks the health of the application components of their Simpl-Open agent | 3 |
| [SIMPL-2932](L1-SIMPL-2932/README.md) | A Participant reports on their Simpl-Open agent usage, consumption of resources, and business actions | 9 |
| [SIMPL-2940](L1-SIMPL-2940/README.md) | A Participant logs the usage of Simpl-Open agent components | 21 |
| [SIMPL-2953](L1-SIMPL-2953/README.md) | A Participant logs business actions | 39 |
| [SIMPL-3884](L1-SIMPL-3884/README.md) | A Participant stores logs and metrics | 2 |
| [SIMPL-20061](L1-SIMPL-20061/README.md) | A Participant generates alerts on their Simpl-Open agent usage, consumption of resources, and business actions | 12 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-10777</a> <b>L0</b> · BP12B - Single node logging &amp; monitoring</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2881/README.md">SIMPL-2881</a> <b>L1</b> · A Consumer and Provider log the consumption of infrastructure resources</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2881/L2-SIMPL-2884/README.md">SIMPL-2884</a> <b>L2</b> · A Consumer and Provider log metrics when infrastructure resources are consumed</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2881/L2-SIMPL-2884/Epic-SIMPL-4115/README.md">SIMPL-4115</a> <b>Epic</b> · A Consumer collects metrics when they consume infrastructure resources</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2881/L2-SIMPL-2884/Epic-SIMPL-4115/Story-SIMPL-11284/README.md">SIMPL-11284</a> <b>User story</b> · Consumer monitors infrastructure consumption of its data/infra provider · <i>In development</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2881/L2-SIMPL-2884/Epic-SIMPL-20414/README.md">SIMPL-20414</a> <b>Epic</b> · A Provider collects metrics when their infrastructure resources are consumed by a Consumer</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2881/L2-SIMPL-2884/Epic-SIMPL-20414/Story-SIMPL-28707/README.md">SIMPL-28707</a> <b>User story</b> · Provider’s agent ingests the metrics related to the Consumer consumption of the infrastructure resources · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2893/README.md">SIMPL-2893</a> <b>L1</b> ·  A Consumer and Provider log the consumption of data and application resources</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2893/L2-SIMPL-2894/README.md">SIMPL-2894</a> <b>L2</b> · A Consumer and Provider log metrics when data resources are transferred through their agent</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2893/L2-SIMPL-2894/Epic-SIMPL-4116/README.md">SIMPL-4116</a> <b>Epic</b> · A Consumer collects metrics when data resources are transferred through their agent</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2893/L2-SIMPL-2894/Epic-SIMPL-4116/Story-SIMPL-35986/README.md">SIMPL-35986</a> <b>User story</b> · Generation of metrics during a data transfer · <i>Planned</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2893/L2-SIMPL-2894/Epic-SIMPL-20889/README.md">SIMPL-20889</a> <b>Epic</b> · A Provider collects metrics when data resources are transferred through their agent</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2893/L2-SIMPL-2966/README.md">SIMPL-2966</a> <b>L2</b> · A Consumer and Provider collect logs when an application is used on the infrastructure of a Provider</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2893/L2-SIMPL-2966/Epic-SIMPL-20891/README.md">SIMPL-20891</a> <b>Epic</b> · A Consumer collects logs when an application is used on the infrastructure of a Provider</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2893/L2-SIMPL-2966/Epic-SIMPL-20892/README.md">SIMPL-20892</a> <b>Epic</b> · A Provider collects logs when an application is used on their infrastructure by a Consumer</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2893/L2-SIMPL-20888/README.md">SIMPL-20888</a> <b>L2</b> · A Consumer and Provider collect logs when an data resource is used on the infrastructure of a Provider</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2893/L2-SIMPL-20888/Epic-SIMPL-20893/README.md">SIMPL-20893</a> <b>Epic</b> · A Consumer collects logs when the data resource is used on the infrastructure of a Provider</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2893/L2-SIMPL-20888/Epic-SIMPL-20894/README.md">SIMPL-20894</a> <b>Epic</b> · A Provider collects logs when the data resource is used on their infrastructure by a Consumer</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2918/README.md">SIMPL-2918</a> <b>L1</b> · A Participant monitors their Simpl-Open agent usage, consumption of resources, and business actions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2918/L2-SIMPL-2916/README.md">SIMPL-2916</a> <b>L2</b> · A Participant uses pre-configured dashboards for monitoring</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2918/L2-SIMPL-2916/Epic-SIMPL-10742/README.md">SIMPL-10742</a> <b>Epic</b> · A Participant uses pre-configured dashboards for monitoring</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-2916/Epic-SIMPL-10742/Story-SIMPL-4646/README.md">SIMPL-4646</a> <b>User story</b> · Create an Agent Usage Monitoring dashboard presenting system logs · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-2916/Epic-SIMPL-10742/Story-SIMPL-4741/README.md">SIMPL-4741</a> <b>User story</b> · Add Infrastructure Metrics to the Agent Usage Monitoring dashboard · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-2916/Epic-SIMPL-10742/Story-SIMPL-5928/README.md">SIMPL-5928</a> <b>User story</b> · Adjust agent usage monitoring dashboard based on user feedback · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-2916/Epic-SIMPL-10742/Story-SIMPL-11279/README.md">SIMPL-11279</a> <b>User story</b> · Identify degradations on Agent Service Health Dashboard · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-2916/Epic-SIMPL-10742/Story-SIMPL-28986/README.md">SIMPL-28986</a> <b>User story</b> · Create Security Logs Dashboard in Kibana · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2918/L2-SIMPL-2916/Epic-SIMPL-23037/README.md">SIMPL-23037</a> <b>Epic</b> · A Participant uses pre-configured dashboards for monitoring business events</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-2916/Epic-SIMPL-23037/Story-SIMPL-12455/README.md">SIMPL-12455</a> <b>User story</b> · A Summary Overview Dashboard for Business Events for Business Admin · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2918/L2-SIMPL-2916/Epic-SIMPL-27160/README.md">SIMPL-27160</a> <b>Epic</b> · A Participant uses pre-configured dashboards for monitoring energy efficiency [Extension]</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-2916/Epic-SIMPL-27160/Story-SIMPL-32789/README.md">SIMPL-32789</a> <b>User story</b> · [UI] A Participant uses pre-configured dashboards for monitoring energy efficiency · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2918/L2-SIMPL-2917/README.md">SIMPL-2917</a> <b>L2</b> · A Participant creates and configures custom dashboards for monitoring</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-2917/Epic-SIMPL-8662/README.md">SIMPL-8662</a> <b>Epic</b> · A Participant creates and configures custom dashboards for monitoring</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-2917/Epic-SIMPL-16065/README.md">SIMPL-16065</a> <b>Epic</b> · Governance Authority views logged credential action records</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-2917/Epic-SIMPL-16066/README.md">SIMPL-16066</a> <b>Epic</b> · Participant views logged credential installation events</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-2917/Epic-SIMPL-23070/README.md">SIMPL-23070</a> <b>Epic</b> · Participant creates and configures custom dashboards for monitoring business events</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2918/L2-SIMPL-4417/README.md">SIMPL-4417</a> <b>L2</b> · A Participant deploys pre-configured dashboards for monitoring</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2918/L2-SIMPL-4417/Epic-SIMPL-4737/README.md">SIMPL-4737</a> <b>Epic</b> · A Participant deploys pre-configured dashboards for monitoring</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-4417/Epic-SIMPL-4737/Story-SIMPL-4729/README.md">SIMPL-4729</a> <b>User story</b> · Create a business monitoring dashboard in Kibana · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-4417/Epic-SIMPL-4737/Story-SIMPL-4736/README.md">SIMPL-4736</a> <b>User story</b> · Save the business monitoring dashboard as code · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-4417/Epic-SIMPL-4737/Story-SIMPL-4738/README.md">SIMPL-4738</a> <b>User story</b> · Deploy automatically the business monitoring dashboard · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2918/L2-SIMPL-4417/Epic-SIMPL-4737/Story-SIMPL-5840/README.md">SIMPL-5840</a> <b>User story</b> · Adjust business monitoring dashboard based on user feedback · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2923/README.md">SIMPL-2923</a> <b>L1</b> · A Participant checks the health of the application components of their Simpl-Open agent</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2923/L2-SIMPL-2924/README.md">SIMPL-2924</a> <b>L2</b> · A Participant performs a health check on the application components of their Simpl-Open agent</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2923/L2-SIMPL-2924/Epic-SIMPL-20372/README.md">SIMPL-20372</a> <b>Epic</b> · A Participant checks the health of the application components of their Simpl-Open agent</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2923/L2-SIMPL-2924/Epic-SIMPL-20372/Story-SIMPL-14637/README.md">SIMPL-14637</a> <b>User story</b> · System Administrator updates health check monitoring services · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2932/README.md">SIMPL-2932</a> <b>L1</b> · A Participant reports on their Simpl-Open agent usage, consumption of resources, and business actions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2932/L2-SIMPL-18778/README.md">SIMPL-18778</a> <b>L2</b> · A Participant creates and exports reports</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2932/L2-SIMPL-18778/Epic-SIMPL-9904/README.md">SIMPL-9904</a> <b>Epic</b> · A Participant creates a report for their logs, metrics and stored alerts</div>
<details>
<summary><a href="L1-SIMPL-2932/L2-SIMPL-18778/Epic-SIMPL-19822/README.md">SIMPL-19822</a> <b>Epic</b> · A Participant exports a report created for their logs, metrics and stored alerts</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2932/L2-SIMPL-18778/Epic-SIMPL-19822/Story-SIMPL-8957/README.md">SIMPL-8957</a> <b>User story</b> · Export Kibana reports into PDF files · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2932/L2-SIMPL-18778/Epic-SIMPL-23073/README.md">SIMPL-23073</a> <b>Epic</b> · A Participant creates a report for their business logs and stored alerts</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2932/L2-SIMPL-18778/Epic-SIMPL-23074/README.md">SIMPL-23074</a> <b>Epic</b> · A Participant exports a report created for their business logs and stored alerts</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2932/L2-SIMPL-18779/README.md">SIMPL-18779</a> <b>L2</b> · A Participant retrieves logs and metrics for reporting</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2932/L2-SIMPL-18779/Epic-SIMPL-9903/README.md">SIMPL-9903</a> <b>Epic</b> · A Participant retrieves logs, metrics and stored alerts for reporting</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2932/L2-SIMPL-18779/Epic-SIMPL-23072/README.md">SIMPL-23072</a> <b>Epic</b> · A Participant retrieves business logs and stored alerts for reporting</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2940/README.md">SIMPL-2940</a> <b>L1</b> · A Participant logs the usage of Simpl-Open agent components</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2940/L2-SIMPL-2941/README.md">SIMPL-2941</a> <b>L2</b> · A Participant captures technical logs generated by the (software) components of their Simpl-Open agent</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2940/L2-SIMPL-2941/Epic-SIMPL-4103/README.md">SIMPL-4103</a> <b>Epic</b> · A Participant collects technical logs generated by the (software) components of their Simpl-Open agent</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2940/L2-SIMPL-2941/Epic-SIMPL-4103/Story-SIMPL-5838/README.md">SIMPL-5838</a> <b>User story</b> · Integrate application log ingestion components · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2940/L2-SIMPL-2945/README.md">SIMPL-2945</a> <b>L2</b> · A Participant captures technical logs generated by the infrastructure on which their Simpl-Open agent is deployed</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2940/L2-SIMPL-2945/Epic-SIMPL-4102/README.md">SIMPL-4102</a> <b>Epic</b> · A Participant collects technical logs generated by the infrastructure on which their Simpl-Open agent is deployed</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2940/L2-SIMPL-2945/Epic-SIMPL-4102/Story-SIMPL-3846/README.md">SIMPL-3846</a> <b>User story</b> · Ingest System Logs from all components deployed in Monitoring development environment · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2940/L2-SIMPL-2945/Epic-SIMPL-4102/Story-SIMPL-5933/README.md">SIMPL-5933</a> <b>User story</b> · Ingest System Logs from all deployed components · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2940/L2-SIMPL-2946/README.md">SIMPL-2946</a> <b>L2</b> · A Participant logs infrastructure metrics generated by the infrastructure on which their Simpl-Open agent is deployed</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2940/L2-SIMPL-2946/Epic-SIMPL-4101/README.md">SIMPL-4101</a> <b>Epic</b> · A Participant collects infrastructure metrics generated by the infrastructure on which their Simpl-Open agent is deployed</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2940/L2-SIMPL-2946/Epic-SIMPL-4101/Story-SIMPL-3844/README.md">SIMPL-3844</a> <b>User story</b> · Ingest K8s infrastructure metrics to display in Kibana · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2940/L2-SIMPL-2969/README.md">SIMPL-2969</a> <b>L2</b> · A Participant logs the Tier 1 access attempts to their Simpl-Open agent</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2940/L2-SIMPL-2969/Epic-SIMPL-16743/README.md">SIMPL-16743</a> <b>Epic</b> · A Participant logs Tier 1 access attempts to their Simpl-Open agent</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2940/L2-SIMPL-2970/README.md">SIMPL-2970</a> <b>L2</b> · A Participant logs security events generated by the components of their Simpl-Open agent</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2940/L2-SIMPL-2970/Epic-SIMPL-21587/README.md">SIMPL-21587</a> <b>Epic</b> · A Participant logs security events</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2940/L2-SIMPL-2970/Epic-SIMPL-21587/Story-SIMPL-8819/README.md">SIMPL-8819</a> <b>User story</b> · Participant detects and monitors security-relevant logs · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2940/L2-SIMPL-2970/Epic-SIMPL-21587/Story-SIMPL-28983/README.md">SIMPL-28983</a> <b>User story</b> · Provision Security Logging Resources with Helm Chart · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2940/L2-SIMPL-2970/Epic-SIMPL-21587/Story-SIMPL-28984/README.md">SIMPL-28984</a> <b>User story</b> · Create a dedicated security logs index · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2940/L2-SIMPL-2970/Epic-SIMPL-21587/Story-SIMPL-28985/README.md">SIMPL-28985</a> <b>User story</b> · Route Security Events to the Security Logs Index · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2940/L2-SIMPL-2970/Epic-SIMPL-27158/README.md">SIMPL-27158</a> <b>Epic</b> · A Participant logs security events [Extension CSIRT]</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2940/L2-SIMPL-4421/README.md">SIMPL-4421</a> <b>L2</b> · A Participant logs the Tier 2 transactions of their Simpl-Open agent</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2940/L2-SIMPL-4421/Epic-SIMPL-21588/README.md">SIMPL-21588</a> <b>Epic</b> · A Participant logs Tier 2 transactions of their Simpl-Open agent</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2953/README.md">SIMPL-2953</a> <b>L1</b> · A Participant logs business actions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2953/L2-SIMPL-2949/README.md">SIMPL-2949</a> <b>L2</b> · A Participant logs business actions when they are performed</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-531/README.md">SIMPL-531</a> <b>Epic</b> · [ENABLER] Set-up the base standard ELK infrastructure</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-531/Story-SIMPL-561/README.md">SIMPL-561</a> <b>User story</b> · [ENABLER] set-up DEV environment for the Monitoring team · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-531/Story-SIMPL-562/README.md">SIMPL-562</a> <b>User story</b> · [ENABLER] set-up ELK COTS deployment mechanism · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-531/Story-SIMPL-563/README.md">SIMPL-563</a> <b>User story</b> · [ENABLER] Get Elastic ELK images · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-531/Story-SIMPL-564/README.md">SIMPL-564</a> <b>User story</b> · [ENABLER] Get common tools required for ELK operations · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-531/Story-SIMPL-565/README.md">SIMPL-565</a> <b>User story</b> · [ENABLER] Set-up for ingress controller for ELK products · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-531/Story-SIMPL-567/README.md">SIMPL-567</a> <b>User story</b> · [ENABLER] Deploy ELK with Argo CD on DEV · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-4113/README.md">SIMPL-4113</a> <b>Epic</b> · [Enabler] Ingest Business Logs into Monitoring infrastructure</div>
<details>
<summary><a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/README.md">SIMPL-16063</a> <b>Epic</b> · Governance Authority logs credential actions</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/Story-SIMPL-18637/README.md">SIMPL-18637</a> <b>User story</b> · [API][IMPROVEMENT] Dataspace Governance Authority provides a reason when issuing a credential · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/Story-SIMPL-18647/README.md">SIMPL-18647</a> <b>User story</b> · [API][IMPROVEMENT] Dataspace Governance Authority provides a reason when changing a credential status · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/Story-SIMPL-18650/README.md">SIMPL-18650</a> <b>User story</b> · [API][IMPROVEMENT] Dataspace Governance Authority provides a reason when updating a participant's automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/Story-SIMPL-18656/README.md">SIMPL-18656</a> <b>User story</b> · [API][IMPROVEMENT] Dataspace Governance Authority provides a reason when creating a participant's automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/Story-SIMPL-18657/README.md">SIMPL-18657</a> <b>User story</b> · [API][IMPROVEMENT] Dataspace Governance Authority provides a reason when deleting a participant's automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/Story-SIMPL-18699/README.md">SIMPL-18699</a> <b>User story</b> · [UI][IMPROVEMENT] Dataspace Governance Authority user provides a reason when managing participant-scoped automatic renewal configuration · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/Story-SIMPL-19507/README.md">SIMPL-19507</a> <b>User story</b> · [UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when managing credentials from the table · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/Story-SIMPL-19512/README.md">SIMPL-19512</a> <b>User story</b> · [UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when suspending or reactivating a participant · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/Story-SIMPL-19531/README.md">SIMPL-19531</a> <b>User story</b> · [UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when renewing a participant's credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/Story-SIMPL-19821/README.md">SIMPL-19821</a> <b>User story</b> · [UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when revoking a participant's credentials from the participant list · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16063/Story-SIMPL-19823/README.md">SIMPL-19823</a> <b>User story</b> · [UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when revoking, suspending, or reactivating a participant's active credentials · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16064/README.md">SIMPL-16064</a> <b>Epic</b> · Participant logs credential actions</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16064/Story-SIMPL-18664/README.md">SIMPL-18664</a> <b>User story</b> · [API][IMPROVEMENT] Participant provides a reason when uploading a credential · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16064/Story-SIMPL-18694/README.md">SIMPL-18694</a> <b>User story</b> · [UI][IMPROVEMENT] Participant provides a reason when uploading and installing credentials · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-16064/Story-SIMPL-19506/README.md">SIMPL-19506</a> <b>User story</b> · [UI][IMPROVEMENT] Participant provides a reason when installing a credential from the keypair detail view · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-19558/README.md">SIMPL-19558</a> <b>Epic</b> · A Participant logs business actions when they are performed</div>
<details>
<summary><a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-24991/README.md">SIMPL-24991</a> <b>Epic</b> · Governance Authority logs federation actions</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-24991/Story-SIMPL-25331/README.md">SIMPL-25331</a> <b>User story</b> · Governance Authority logs federation actions · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-24991/Story-SIMPL-31450/README.md">SIMPL-31450</a> <b>User story</b> · [IMPROVEMENT] Governance Authority logs ephemeral proof validation failures · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-27208/README.md">SIMPL-27208</a> <b>Epic</b> · Data provider logs business actions performed on consent assertions</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-27208/Story-SIMPL-28597/README.md">SIMPL-28597</a> <b>User story</b> · Data Provider logs business actions performed on consent assertions · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-31430/README.md">SIMPL-31430</a> <b>Epic</b> · Governance Authority tracks business actions on onboarding data deletions</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-31430/Story-SIMPL-31516/README.md">SIMPL-31516</a> <b>User story</b> · Governance Authority tracks business actions on onboarding data deletions · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-31431/README.md">SIMPL-31431</a> <b>Epic</b> · Governance Authority tracks participant profile updates</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-31431/Story-SIMPL-31517/README.md">SIMPL-31517</a> <b>User story</b> · Governance Authority tracks participant profile updates · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-31432/README.md">SIMPL-31432</a> <b>Epic</b> · Participant tracks participant profile updates</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-31432/Story-SIMPL-31518/README.md">SIMPL-31518</a> <b>User story</b> · Participant tracks participant profile updates · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-31451/README.md">SIMPL-31451</a> <b>Epic</b> · Participant logs security failures during tier 2 communication</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-2953/L2-SIMPL-2949/Epic-SIMPL-31451/Story-SIMPL-31456/README.md">SIMPL-31456</a> <b>User story</b> · Participant automatically logs for failures during tier 2 communication · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-3884/README.md">SIMPL-3884</a> <b>L1</b> · A Participant stores logs and metrics</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-3884/L2-SIMPL-2967/README.md">SIMPL-2967</a> <b>L2</b> · A Participant stores logs and metrics in a common standard file format</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-3884/L2-SIMPL-2967/Epic-SIMPL-4114/README.md">SIMPL-4114</a> <b>Epic</b> · A Participant stores logs and metrics in a common standard file format</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-20061/README.md">SIMPL-20061</a> <b>L1</b> · A Participant generates alerts on their Simpl-Open agent usage, consumption of resources, and business actions</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-20061/L2-SIMPL-2929/README.md">SIMPL-2929</a> <b>L2</b> · A Participant generates and sends alerts </summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-20061/L2-SIMPL-2929/Epic-SIMPL-20377/README.md">SIMPL-20377</a> <b>Epic</b> · A Participant generates and sends alerts</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-20061/L2-SIMPL-2929/Epic-SIMPL-20377/Story-SIMPL-29268/README.md">SIMPL-29268</a> <b>User story</b> · Create a Notification Service · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-20061/L2-SIMPL-2929/Epic-SIMPL-20377/Story-SIMPL-29967/README.md">SIMPL-29967</a> <b>User story</b> · The predefined recipients of an alert receive a notification · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-20061/L2-SIMPL-2929/Epic-SIMPL-23079/README.md">SIMPL-23079</a> <b>Epic</b> · A Participant generates and sends alerts related to business events</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-20061/L2-SIMPL-2930/README.md">SIMPL-2930</a> <b>L2</b> · A Participant stores the alerts</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-20061/L2-SIMPL-2930/Epic-SIMPL-10739/README.md">SIMPL-10739</a> <b>Epic</b> · A Participant stores the alerts</div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-20061/L2-SIMPL-2930/Epic-SIMPL-23078/README.md">SIMPL-23078</a> <b>Epic</b> · A Participant stores the alerts related to business events</div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-20061/L2-SIMPL-3180/README.md">SIMPL-3180</a> <b>L2</b> · A Participant creates and configures alerts</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-20061/L2-SIMPL-3180/Epic-SIMPL-9471/README.md">SIMPL-9471</a> <b>Epic</b> · A Participant creates and configures alerts</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-20061/L2-SIMPL-3180/Epic-SIMPL-9471/Story-SIMPL-10238/README.md">SIMPL-10238</a> <b>User story</b> · System Administrator implement Alerting functionality for Elasticsearch Cluster · <i>Developed</i></div>
</blockquote>
</details>
<div>&emsp;&thinsp;<a href="L1-SIMPL-20061/L2-SIMPL-3180/Epic-SIMPL-23077/README.md">SIMPL-23077</a> <b>Epic</b> · A Participant creates and configures alerts for business events</div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>

---

_Generated by `tools/build-requirements/build.py` from the foundations repositories `requirements` and `business-processes`. Manual changes here will be overwritten._
