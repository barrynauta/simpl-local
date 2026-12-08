> **Simpl-Open requirements.** [Requirements index](../README.md) · [PBI Browser](../pbi-browser.md#pbi-browser) · [Traceability Tree](../pbi-browser.md#traceability-tree)

<!--
key: SIMPL-16072
type: L0 Requirement
summary: "SA02 – Data processing services used by a Participant"
status: In Progress
priority: Low
impact_on: Business
published: "Yes"
requirement_type: [Functional]
requirement_version: "1.0"
children: [SIMPL-14170, SIMPL-14255, SIMPL-23796, SIMPL-23799, SIMPL-23801, SIMPL-23802, SIMPL-23803, SIMPL-23804, SIMPL-24141]
created: 2025-07-28
updated: 2026-12-06
-->

# SA02 – Data processing services used by a Participant

> **Trace:** [Requirements](../README.md) › SA02 · SIMPL-16072 (L0)
>
> **L0 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Business**
>
> **See also:** [Business process description](business-process.md)

<!-- field: description -->
## Description

Link SA02: SA02 – Data processing services used by a Participant - SIMPL - Confluence

---

<!-- field: linked_page -->
## SA02 – Data processing services used by a Participant

##### Overview

This supporting activity serves to present a set of data processing services that enable both _Data Providers_ and _Data Consumers_ to prepare, analyse and explore their datasets. In the context of Simpl-Open data processing encompasses data preparation, data analytics and data visualisation.

Data preparation is based on ETL (Extract, Transform, Load) processing, a structured approach for extracting data from multiple sources, transforming it into a consistent and usable format, and making it available for other uses, for example for publication in the catalogue or for further analysis. For less technical users, Simpl-Open provides minimal services that support common preparation tasks and also serve as practical examples that Participants can reuse or extend. For more technical users, Simpl-Open also offers libraries to implement their own custom services and workflow, allowing them to manage and transform data according to their specific needs.

In addition to data preparation, this supporting activity also covers data analytics and data visualisation. These capabilities allow Participants to analyse datasets, identify patterns and trends, and explore results through visual representations, supporting both operational and strategic decision-making. Analytics and visualisation functionalities are not tightly coupled to predefined workflows and can be leveraged independently.

These services provided by Simpl-Open will be made available in the Simpl-Open agent **.** Some services will be available as part of the deployment of Simpl-Open, others can be **added by the participants.**

The ETL offered services are:

_**1. Data standard-format processing**_

These services support _Participants (either Provider and Consumer)_ in processing different types of dataset in standard formats.

_**2. Data curation services**_

These services support _Participants (either Provider and Consumer)_ in data curation. This includes cleaning, normalising, and filtering datasets based on specific conditions to improve their quality, consistency, and suitability for further analysis and use.

_**3. Data aggregation services**_

These services support _Participants (either Provider and Consumer)_ in data aggregation, This includes grouping records by one or more keys and summarising values using metrics such as sum, average, count, or minimum/maximum, to consolidate information and produce specific data views that support analysis and reporting.

_**4. Pseudonymisation and anonymisation services**_

These services support _Participants (either Provider and Consumer)_ in protecting personal data, as well as business-critical information, confidential datasets, and other sensitive records, by enabling the application of a range of data protection techniques.

**Pseudonymisation** allows for reversible transformations, making it possible to re-identify data subjects when justified, through the use of securely managed auxiliary information. **Anonymisation**, on the other hand, ensures that data is irreversibly transformed in such a way that no direct or indirect link to the original data subjects remains.

_**5. Data quality check services**_

These services support _Participants (both Provider and Consumer)_ in performing automated data quality checks. This includes executing automatic validations based on user-defined metrics and quality gates, ensuring that datasets meet the required quality standards before being used or shared.

Simpl-Open also shall provide libraries to enable the creation of custom services and the definition of complete ETL workflows, covering all stages of the process, from data extraction to data loading including data harvesting, data cleansing, normalisation, aggregation, filtering, reshaping, parsing and data quality checks.

This approach ensures maximum flexibility for both less technical and more advanced users, allowing Participants to define their own workflows, which can be executed through the data orchestration functionality provided by Simpl-Open (SA01).

##### Actors

The following actors are involved:

- _Participant (Provider and Consumer)_

##### Assumptions

The following assumptions are made:

- The pseudonymisation and anonymisation services allow users to balance data protection with data utility by selecting and applying the most appropriate techniques based on their operational needs. However, users retain full responsibility for making informed decisions on the data to be processed and the techniques to be used, validating the effectiveness of the chosen methods, and managing any associated risks, as the services provide support but does not replace expert judgment.

##### Prerequisites

The following prerequisites must be fulfilled:

- **Participant onboarded _:_ ** The _Participant_ should have successfully completed the onboarding business process (Business Process 3A);
- **End user authenticated & authorised:** The _End-User_ is authenticated and has the appropriate role and permissions to perform the steps in the process (Business Process 3B).

##### Details

The following shows the details business process diagram and gives the step descriptions.

![SA02. Data processing services used by a Participant](media/SA02__Data-processing-services-used-by-a-Participant.png){width=1100}

**Trigger data processing services**

The _Participant (either Provider or Consumer)_ decides to use one of the available data processing services offered by Simpl-Open based on their operational needs.

**SA02.01 Data standard-format processing**

The _Participant (either Provider or Consumer)_, after evaluating the dataset and the context of use, decides that it is necessary to prepare it for future uses or analysis. The dataset is then ingested into their process and, after being appropriately transformed, is loaded into the appropriate target systems.

**SA02.02 Data harvesting**

The _Participant (either Provider or Consumer)_, during the extraction phase of their process, decides to perform data harvesting, intended as web scraping, enabling the automated extraction of information from HTML pages by fetching the pages, parsing them, and extracting the relevant content.

**SA02.03 Data curation**

The _Participant (either Provider or Consumer)_ decides to add a data curation phase to their process in order to improve dataset quality and consistency through data cleansing (such as removing duplicated records, filling missing values, standardising categorical values, and correcting typos), data normalisation (including the standardisation of date and time formats, numeric values, and geographic data), and data transformation activities (such as filtering relevant records, reshaping datasets, and parsing unstructured or semi-structured fields to support further analysis and use).

**SA02.04 Data aggregation**

The _Participant (either Provider or Consumer)_ decides to add a data aggregation phase to their process in order to consolidate information and produce specific data views by grouping records based on one or more keys or summarising values using aggregation metrics such as sum, average, count, and minimum or maximum, thereby supporting analysis and reporting.

**SA02.05 Data pseudonymisation**

The _Participant (either Provider or Consumer)_, after evaluating the dataset and the context of use, decides to apply a pseudonymisation technique on the dataset. This technique can either be configured by the Participant at execution time or a configuration from a previous workflow execution can be reused in a subsequent execution.

**SA02.06 Data anonymisation**

The _Participant (either Provider or Consumer)_, after evaluating the dataset and the context of use, decides to apply an anonymisation technique on the dataset. This technique can either be configured by the Participant at execution time or a configuration from a previous workflow execution can be reused in a subsequent execution.

**SA02.07 Data quality checks**

The _Participant (either Provider or Consumer)_ also decides to add a data quality checking phase to their process in order to ensure that only high-quality and reliable data are made available for further use and analysis, by performing automatic validations based on defined metrics and quality gates.

**SA02.08 Data analytics**

The Participant (either Provider or Consumer), after preparing the dataset, decides to perform data analytics activities in order to analyse the data, identify patterns, trends, or relationships, and generate insights that support operational or strategic decision-making.

**SA02.09 Data visualisation**

The Participant (either Provider or Consumer) decides to use data visualisation capabilities to explore and present data and analytical results through visual representations, facilitating interpretation, communication, and decision-making.

**SA02.10 Data profiling**

The Participant (either Provider or Consumer) decides to use data profiling to collect descriptive statistics on the data, collect data types, tag data with keywords and other steps. It helps in analysing data, implementing a data governance strategy and determining data quality.

**Outcomes:**

- The _Participant_ (either _Provider_ or _Consumer_) used the data standard-format processing services.
- The _Participant_ (either _Provider_ or _Consumer_) used the data harvesting services.
- The _Participant_ (either _Provider_ or _Consumer_) used the data curation services.
- The _Participant_ (either _Provider_ or _Consumer_) used the data aggregation services.
- The _Participant_ (either _Provider_ or _Consumer_) used the data pseudonymisation services.
- The _Participant_ (either _Provider_ or _Consumer_) used the data anonymisation services.
- The _Participant_ (either _Provider_ or _Consumer_) used the data quality check services.
- The Participant (either Provider or Consumer) performed data analytics activities.

- The Participant (either Provider or Consumer) used data visualisation capabilities.

- The Participant (either Provider or Consumer) used data profiling capabilities.

---

<!-- field: relations -->
## Relations

**Children**

- 🔗 [SIMPL-14170 - Participant - pseudonymises a dataset](L1-SIMPL-14170/README.md) (L1 Requirement)
- 🔗 [SIMPL-14255 - Participant - anonymises a dataset](L1-SIMPL-14255/README.md) (L1 Requirement)
- 🔗 [SIMPL-23796 - A Participant performs data analytics and data visualisation](L1-SIMPL-23796/README.md) (L1 Requirement)
- 🔗 [SIMPL-23799 - A Participant performs data quality checks](L1-SIMPL-23799/README.md) (L1 Requirement)
- 🔗 [SIMPL-23801 - A Participant aggregates data](L1-SIMPL-23801/README.md) (L1 Requirement)
- 🔗 [SIMPL-23802 - A Participant curates data](L1-SIMPL-23802/README.md) (L1 Requirement)
- 🔗 [SIMPL-23803 - A Participant harvests data](L1-SIMPL-23803/README.md) (L1 Requirement)
- 🔗 [SIMPL-23804 - A Participant processes datasets in standard formats](L1-SIMPL-23804/README.md) (L1 Requirement)
- 🔗 [SIMPL-24141 - A Participant profiles a dataset](L1-SIMPL-24141/README.md) (L1 Requirement)

## What this folder holds

This page is the L0 item SIMPL-16072, which stands for the business process. Under it are 9 high-level requirements (L1), each with its detailed requirements (L2), the Epics that deliver them and the user stories that build them. In total **76 items:** 1 L0, 9 L1, 14 L2, 21 Epic, 31 User story.

| L1 | High-level requirement | Items under it |
| --- | --- | --- |
| [SIMPL-14170](L1-SIMPL-14170/README.md) | Participant - pseudonymises a dataset | 11 |
| [SIMPL-14255](L1-SIMPL-14255/README.md) | Participant - anonymises a dataset | 18 |
| [SIMPL-23796](L1-SIMPL-23796/README.md) | A Participant performs data analytics and data visualisation | 2 |
| [SIMPL-23799](L1-SIMPL-23799/README.md) | A Participant performs data quality checks | 3 |
| [SIMPL-23801](L1-SIMPL-23801/README.md) | A Participant aggregates data | 3 |
| [SIMPL-23802](L1-SIMPL-23802/README.md) | A Participant curates data | 9 |
| [SIMPL-23803](L1-SIMPL-23803/README.md) | A Participant harvests data | 2 |
| [SIMPL-23804](L1-SIMPL-23804/README.md) | A Participant processes datasets in standard formats | 12 |
| [SIMPL-24141](L1-SIMPL-24141/README.md) | A Participant profiles a dataset | 6 |

## Tree

Every item, with its level and title. Expand an item to see what is under it. User stories also show how far their development is: Planned, In development or Developed.

<details open>
<summary><a href="README.md">SIMPL-16072</a> <b>L0</b> · SA02 – Data processing services used by a Participant</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14170/README.md">SIMPL-14170</a> <b>L1</b> · Participant - pseudonymises a dataset</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14170/L2-SIMPL-14257/README.md">SIMPL-14257</a> <b>L2</b> · Participant - configures and applies pseudonymisation techniques to a dataset</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14170/L2-SIMPL-14257/Epic-SIMPL-14265/README.md">SIMPL-14265</a> <b>Epic</b> · Participant - configures pseudonymisation techniques for a dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14170/L2-SIMPL-14257/Epic-SIMPL-14265/Story-SIMPL-18202/README.md">SIMPL-18202</a> <b>User story</b> · [STRUCTURED DATASET] Participant configures pseudonymisation for structured dataset · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14170/L2-SIMPL-14257/Epic-SIMPL-14265/Story-SIMPL-18284/README.md">SIMPL-18284</a> <b>User story</b> · [UNSTRUCTURED DATASET] Participant configures pseudonymisation for unstructured dataset · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14170/L2-SIMPL-14257/Epic-SIMPL-14543/README.md">SIMPL-14543</a> <b>Epic</b> · Participant - applies pseudonymisation techniques to a dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14170/L2-SIMPL-14257/Epic-SIMPL-14543/Story-SIMPL-18052/README.md">SIMPL-18052</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] Participant applies pseudonymization techniques to structured dataset · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14170/L2-SIMPL-14257/Epic-SIMPL-14543/Story-SIMPL-18059/README.md">SIMPL-18059</a> <b>User story</b> · [OP DAGSTER] [UNSTRUCTURED DATASET] Participant applies pseudonymisation techniques to unstructured dataset · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14170/L2-SIMPL-14258/README.md">SIMPL-14258</a> <b>L2</b> · Participant - re-identifies the original dataset</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14170/L2-SIMPL-14258/Epic-SIMPL-14266/README.md">SIMPL-14266</a> <b>Epic</b> · Participant - restores original data within a dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14170/L2-SIMPL-14258/Epic-SIMPL-14266/Story-SIMPL-18348/README.md">SIMPL-18348</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] Participant restores original values in a structured dataset · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14170/L2-SIMPL-14258/Epic-SIMPL-14266/Story-SIMPL-18352/README.md">SIMPL-18352</a> <b>User story</b> · [OP DAGSTER] [UNSTRUCTURED DATASET] Participant restores original values in an unstructured dataset · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14255/README.md">SIMPL-14255</a> <b>L1</b> · Participant - anonymises a dataset</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14255/L2-SIMPL-14260/README.md">SIMPL-14260</a> <b>L2</b> · Participant - configures and applies anonymisation techniques to a dataset</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14267/README.md">SIMPL-14267</a> <b>Epic</b> · Participant - configures field-level anonymisation techniques for a dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14267/Story-SIMPL-18285/README.md">SIMPL-18285</a> <b>User story</b> · [STRUCTURED DATASET] Participant configures field-level anonymisation for structured dataset · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14267/Story-SIMPL-18286/README.md">SIMPL-18286</a> <b>User story</b> · [UNSTRUCTURED DATASET] Participant configures field-level anonymisation for unstructured dataset · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14269/README.md">SIMPL-14269</a> <b>Epic</b> · Participant - configures dataframe-level anonymisation techniques for a dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14269/Story-SIMPL-16357/README.md">SIMPL-16357</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [L-DIVERSITY TECHNIQUE] Setting l-diversity configuration parameters · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14269/Story-SIMPL-16358/README.md">SIMPL-16358</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [L-DIVERSITY TECHNIQUE] Validating l-diversity configuration parameters · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14269/Story-SIMPL-16361/README.md">SIMPL-16361</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [K-ANONYMITY TECHNIQUE] Setting k-anonymity configuration parameters · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14269/Story-SIMPL-16440/README.md">SIMPL-16440</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [K-ANONYMITY TECHNIQUE] Validating k-anonymity configuration parameters · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14269/Story-SIMPL-16574/README.md">SIMPL-16574</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [T-CLOSENESS TECHNIQUE] Setting t-closeness configuration parameters · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14269/Story-SIMPL-16580/README.md">SIMPL-16580</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [T-CLOSENESS TECHNIQUE] Validating t-closeness configuration parameters · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14556/README.md">SIMPL-14556</a> <b>Epic</b> · Participant - applies field-level anonymisation techniques to a dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14556/Story-SIMPL-18044/README.md">SIMPL-18044</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] Participant applies field-level anonymisation techniques to structured dataset · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14556/Story-SIMPL-18058/README.md">SIMPL-18058</a> <b>User story</b> · [OP DAGSTER] [UNSTRUCTURED DATASET] Participant applies field-level anonymisation techniques to unstructured dataset · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14562/README.md">SIMPL-14562</a> <b>Epic</b> · Participant - applies dataframe-level anonymisation techniques to a dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14562/Story-SIMPL-14564/README.md">SIMPL-14564</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [L-DIVERSITY TECHNIQUE] Apply l-diversity technique to structured dataset · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14562/Story-SIMPL-15779/README.md">SIMPL-15779</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [K-ANONYMITY TECHNIQUE] Apply k-anonymity technique to structured dataset · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-14255/L2-SIMPL-14260/Epic-SIMPL-14562/Story-SIMPL-15812/README.md">SIMPL-15812</a> <b>User story</b> · [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [T-CLOSENESS TECHNIQUE] Apply t-closeness technique to structured dataset · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23796/README.md">SIMPL-23796</a> <b>L1</b> · A Participant performs data analytics and data visualisation</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23796/L2-SIMPL-23806/README.md">SIMPL-23806</a> <b>L2</b> · A Participant uses data analytics and visualisation tool provided by Simpl-Open</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23796/L2-SIMPL-23806/Epic-SIMPL-23832/README.md">SIMPL-23832</a> <b>Epic</b> · A Participant uses analytics and visualisation tool provided by Simpl-Open</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23799/README.md">SIMPL-23799</a> <b>L1</b> · A Participant performs data quality checks</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23799/L2-SIMPL-23807/README.md">SIMPL-23807</a> <b>L2</b> · A Participant performs data quality checks to ensure high-quality data</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23799/L2-SIMPL-23807/Epic-SIMPL-23836/README.md">SIMPL-23836</a> <b>Epic</b> · A Participant performs data quality checks</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23799/L2-SIMPL-23807/Epic-SIMPL-23836/Story-SIMPL-24636/README.md">SIMPL-24636</a> <b>User story</b> · Participant applies data quality checks operations to datasets · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23801/README.md">SIMPL-23801</a> <b>L1</b> · A Participant aggregates data</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23801/L2-SIMPL-23812/README.md">SIMPL-23812</a> <b>L2</b> · A Participant aggregates data to produce specific data views</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23801/L2-SIMPL-23812/Epic-SIMPL-23835/README.md">SIMPL-23835</a> <b>Epic</b> · A Participant performs data aggregation</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23801/L2-SIMPL-23812/Epic-SIMPL-23835/Story-SIMPL-24348/README.md">SIMPL-24348</a> <b>User story</b> · Participant applies data aggregation operations to datasets · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23802/README.md">SIMPL-23802</a> <b>L1</b> · A Participant curates data</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23802/L2-SIMPL-23813/README.md">SIMPL-23813</a> <b>L2</b> · A Participant cleanses data</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23802/L2-SIMPL-23813/Epic-SIMPL-23833/README.md">SIMPL-23833</a> <b>Epic</b> · A Participant performs data cleaning</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23802/L2-SIMPL-23813/Epic-SIMPL-23833/Story-SIMPL-24334/README.md">SIMPL-24334</a> <b>User story</b> · Participant applies data cleaning operations to datasets · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23802/L2-SIMPL-23814/README.md">SIMPL-23814</a> <b>L2</b> · A Participant normalises data</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23802/L2-SIMPL-23814/Epic-SIMPL-23834/README.md">SIMPL-23834</a> <b>Epic</b> · A Participant performs data normalisation</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23802/L2-SIMPL-23814/Epic-SIMPL-23834/Story-SIMPL-24345/README.md">SIMPL-24345</a> <b>User story</b> · Participant applies data normalisation operations to datasets · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23802/L2-SIMPL-23815/README.md">SIMPL-23815</a> <b>L2</b> · A Participant transforms data</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23802/L2-SIMPL-23815/Epic-SIMPL-23849/README.md">SIMPL-23849</a> <b>Epic</b> · A Participant performs data transformation</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23802/L2-SIMPL-23815/Epic-SIMPL-23849/Story-SIMPL-24349/README.md">SIMPL-24349</a> <b>User story</b> · Participant applies data filtering operation to datasets · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23803/README.md">SIMPL-23803</a> <b>L1</b> · A Participant harvests data</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23803/L2-SIMPL-23816/README.md">SIMPL-23816</a> <b>L2</b> · A Participant harvests data for further processing</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23803/L2-SIMPL-23816/Epic-SIMPL-23848/README.md">SIMPL-23848</a> <b>Epic</b> · A Participant performs data harvesting</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23804/README.md">SIMPL-23804</a> <b>L1</b> · A Participant processes datasets in standard formats</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23804/L2-SIMPL-23817/README.md">SIMPL-23817</a> <b>L2</b> · A Participant processes semi-structured and unstructured dataset types</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23804/L2-SIMPL-23817/Epic-SIMPL-23852/README.md">SIMPL-23852</a> <b>Epic</b> · A Participant writes semi-structured and unstructured dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23804/L2-SIMPL-23817/Epic-SIMPL-23852/Story-SIMPL-24633/README.md">SIMPL-24633</a> <b>User story</b> · Participant writes different types of semi-structured and unstructured datasets to different storage systems · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23804/L2-SIMPL-23817/Epic-SIMPL-24074/README.md">SIMPL-24074</a> <b>Epic</b> · A Participant reads semi-structured and unstructured dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23804/L2-SIMPL-23817/Epic-SIMPL-24074/Story-SIMPL-24634/README.md">SIMPL-24634</a> <b>User story</b> · Participant read different types of semi-structured and unstructured datasets from different storage systems · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23804/L2-SIMPL-23819/README.md">SIMPL-23819</a> <b>L2</b> · A Participant processes structured dataset types</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-23804/L2-SIMPL-23819/Epic-SIMPL-23855/README.md">SIMPL-23855</a> <b>Epic</b> · A Participant writes structured dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23804/L2-SIMPL-23819/Epic-SIMPL-23855/Story-SIMPL-24632/README.md">SIMPL-24632</a> <b>User story</b> · Participant writes different types of structured datasets to different storage systems · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23804/L2-SIMPL-23819/Epic-SIMPL-24162/README.md">SIMPL-24162</a> <b>Epic</b> · A Participant reads structured dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23804/L2-SIMPL-23819/Epic-SIMPL-24162/Story-SIMPL-24631/README.md">SIMPL-24631</a> <b>User story</b> · Participant reads different types of structured datasets from different storage systems · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-23804/L2-SIMPL-23820/README.md">SIMPL-23820</a> <b>L2</b> · A Participant works on a copy of a dataset</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-23804/L2-SIMPL-23820/Epic-SIMPL-23857/README.md">SIMPL-23857</a> <b>Epic</b> · A Participant works on a copy of the dataset</div>
</blockquote>
</details>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24141/README.md">SIMPL-24141</a> <b>L1</b> · A Participant profiles a dataset</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24141/L2-SIMPL-1622/README.md">SIMPL-1622</a> <b>L2</b> · A Participant profiles a dataset using statistical and column-based profiling</summary>
<blockquote>
<details>
<summary><a href="L1-SIMPL-24141/L2-SIMPL-1622/Epic-SIMPL-2074/README.md">SIMPL-2074</a> <b>Epic</b> · Participant profiles a dataset using data profiling service</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24141/L2-SIMPL-1622/Epic-SIMPL-2074/Story-SIMPL-25743/README.md">SIMPL-25743</a> <b>User story</b> · Workflow Data Profiling Execution · <i>Developed</i></div>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24141/L2-SIMPL-1622/Epic-SIMPL-2074/Story-SIMPL-25744/README.md">SIMPL-25744</a> <b>User story</b> · Profiling Workflow E2E Validation · <i>Developed</i></div>
</blockquote>
</details>
<details>
<summary><a href="L1-SIMPL-24141/L2-SIMPL-1622/Epic-SIMPL-2075/README.md">SIMPL-2075</a> <b>Epic</b> · Participant links data profiling results to resource description</summary>
<blockquote>
<div>&emsp;&thinsp;<a href="L1-SIMPL-24141/L2-SIMPL-1622/Epic-SIMPL-2075/Story-SIMPL-25745/README.md">SIMPL-25745</a> <b>User story</b> · Provider links profiling and lineage report to dataset resource description · <i>Developed</i></div>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>
</blockquote>
</details>

---

_Generated by `tools/build-requirements/build.py` from the foundations repositories `requirements` and `business-processes`. Manual changes here will be overwritten._
