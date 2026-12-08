<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / SA02: Data processing services used by a Participant
</div>

# SA02 – Data processing services used by a Participant

> **Requirements:** [SA02 requirements](README.md): the L0 item, its L1 requirements and the full tree.


## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/sa02-data-processing-services-used-participant](https://simpl-programme.ec.europa.eu/book-page/sa02-data-processing-services-used-participant)

> **Captured 15 September 2026** from the source page as revised on 10 September 2026. The previous version of this page (December 2025) described two services only; the source now frames SA02 as the ETL, analytics and visualisation container below and lists nine high-level requirements.

## Overview

This supporting activity presents a set of data processing services that enable both _Data Providers_ and _Data Consumers_ to prepare, analyse and explore their datasets. In the context of Simpl-Open, data processing encompasses data preparation, data analytics and data visualisation.

Data preparation is based on ETL (Extract, Transform, Load) processing: a structured approach for extracting data from multiple sources, transforming it into a consistent and usable format, and making it available for other uses, for example for publication in the catalogue or for further analysis. For less technical users, Simpl-Open provides minimal services that support common preparation tasks and also serve as practical examples that _Participants_ can reuse or extend. For more technical users, Simpl-Open also offers libraries to implement their own custom services and workflows, allowing them to manage and transform data according to their specific needs.

In addition to data preparation, this supporting activity also covers data analytics and data visualisation. These capabilities allow _Participants_ to analyse datasets, identify patterns and trends, and explore results through visual representations, supporting both operational and strategic decision-making. Analytics and visualisation functionalities are not tightly coupled to predefined workflows and can be leveraged independently.

These services will be made available in the Simpl-Open agent. Some services will be available as part of the deployment of Simpl-Open, others can be added by the _Participants_.

The ETL services offered are:

1. **Data standard-format processing**: supports _Participants_ (Provider or Consumer) in processing different types of datasets in standard formats.
2. **Data curation services**: cleaning, normalising and filtering datasets based on specific conditions to improve their quality, consistency and suitability for further analysis and use.
3. **Data aggregation services**: grouping records by one or more keys and summarising values using metrics such as sum, average, count, or minimum/maximum, to consolidate information and produce specific data views that support analysis and reporting.
4. **Pseudonymisation and anonymisation services**: protecting personal data, business-critical information, confidential datasets and other sensitive records through a range of data protection techniques. Pseudonymisation allows reversible transformations, making it possible to re-identify data subjects when justified, through securely managed auxiliary information. Anonymisation ensures that data is irreversibly transformed so that no direct or indirect link to the original data subjects remains.
5. **Data quality check services**: automated data quality checks: executing automatic validations based on user-defined metrics and quality gates, ensuring that datasets meet the required quality standards before being used or shared.

Simpl-Open shall also provide libraries to enable the creation of custom services and the definition of complete ETL workflows, covering all stages from data extraction to data loading, including data harvesting, cleansing, normalisation, aggregation, filtering, reshaping, parsing and data quality checks. This gives both less technical and more advanced users the flexibility to define their own workflows, which can be executed through the data orchestration functionality provided by Simpl-Open ([SA01](../sa01-data-orchestration/business-process.md)).

## Actors

- _Participant_ (Provider and Consumer)

## Assumptions

- The pseudonymisation and anonymisation services allow users to balance data protection with data utility by selecting and applying the most appropriate techniques based on their operational needs. Users retain full responsibility for making informed decisions on the data to be processed and the techniques to be used, validating the effectiveness of the chosen methods, and managing any associated risks. The services provide support but do not replace expert judgment.

## Prerequisites

- **Participant onboarded** - the _Participant_ should have successfully completed the onboarding business process (BP03A).
- **End-User authenticated & authorised** - the End-User is authenticated and has the appropriate role and permissions to perform the steps in the process (BP03B).

![SA02 figure 1](media/sa02-figure-1.png)
*SA02 figure 1 - overview diagram (source: `SA2.png` on the canonical page, 10 September 2026 revision)*

## Process steps

### Trigger: data processing services

The _Participant_ (either _Provider_ or _Consumer_) decides to use one of the available data processing services offered by Simpl-Open, based on their operational needs.

### SA02.01 Data standard-format processing

The _Participant_, after evaluating the dataset and the context of use, decides that it is necessary to prepare it for future uses or analysis. The dataset is ingested into their process and, after being appropriately transformed, is loaded into the appropriate target systems.

### SA02.02 Data harvesting

The _Participant_, during the extraction phase of their process, decides to perform data harvesting, intended as web scraping: the automated extraction of information from HTML pages by fetching the pages, parsing them, and extracting the relevant content.

### SA02.03 Data curation

The _Participant_ decides to add a data curation phase to their process in order to improve dataset quality and consistency through data cleansing (removing duplicated records, filling missing values, standardising categorical values, correcting typos), data normalisation (standardising date and time formats, numeric values, geographic data) and data transformation (filtering relevant records, reshaping datasets, parsing unstructured or semi-structured fields).

### SA02.04 Data aggregation

The _Participant_ decides to add a data aggregation phase to their process in order to consolidate information and produce specific data views by grouping records on one or more keys or summarising values using aggregation metrics such as sum, average, count, minimum or maximum.

### SA02.05 Data pseudonymisation

The _Participant_, after evaluating the dataset and the context of use, decides to apply a pseudonymisation technique on the dataset. The technique can be configured by the _Participant_ at execution time, or a configuration from a previous workflow execution can be reused.

### SA02.06 Data anonymisation

The _Participant_, after evaluating the dataset and the context of use, decides to apply an anonymisation technique on the dataset. The technique can be configured by the _Participant_ at execution time, or a configuration from a previous workflow execution can be reused.

### SA02.07 Data quality checks

The _Participant_ decides to add a data quality checking phase to their process in order to ensure that only high-quality and reliable data are made available for further use and analysis, by performing automatic validations based on defined metrics and quality gates.

### SA02.08 Data analytics

The _Participant_, after preparing the dataset, decides to perform data analytics activities in order to analyse the data, identify patterns, trends or relationships, and generate insights that support operational or strategic decision-making.

### SA02.09 Data visualisation

The _Participant_ decides to use data visualisation capabilities to explore and present data and analytical results through visual representations, facilitating interpretation, communication and decision-making.

### SA02.10 Data profiling

The _Participant_ decides to use data profiling to collect descriptive statistics on the data, collect data types, tag data with keywords and similar steps. It helps in analysing data, implementing a data governance strategy and determining data quality.

## High-level requirements

| ID | Title | Issue ID | Canonical source |
|----|-------|----------|------------------|
| 2.1 | Participant pseudonymises a dataset. | SIMPL-14170 | [21-…](https://simpl-programme.ec.europa.eu/book-page/21-participant-pseudonymises-dataset) |
| 2.2 | Participant anonymises a dataset. | SIMPL-14255 | [22-…](https://simpl-programme.ec.europa.eu/book-page/22-participant-anonymises-dataset) |
| 2.3 | A Participant performs data analytics and data visualisation. | SIMPL-23796 | [23-…](https://simpl-programme.ec.europa.eu/book-page/23-participant-performs-data-analytics-and-data-visualisation) |
| 2.4 | A Participant performs data quality checks. | SIMPL-23799 | [24-…](https://simpl-programme.ec.europa.eu/book-page/24-participant-performs-data-quality-checks) |
| 2.5 | A Participant aggregates data. | SIMPL-23801 | [25-…](https://simpl-programme.ec.europa.eu/book-page/25-participant-aggregates-data) |
| 2.6 | A Participant curates data. | SIMPL-23802 | [26-…](https://simpl-programme.ec.europa.eu/book-page/26-participant-curates-data) |
| 2.7 | A Participant harvests data. | SIMPL-23803 | [27-…](https://simpl-programme.ec.europa.eu/book-page/27-participant-harvests-data) |
| 2.8 | A Participant processes datasets in standard formats. | SIMPL-23804 | [28-…](https://simpl-programme.ec.europa.eu/book-page/28-participant-processes-datasets-standard-formats) |
| 2.9 | A Participant profiles a dataset. | SIMPL-24141 | [29-…](https://simpl-programme.ec.europa.eu/book-page/29-participant-profiles-dataset) |

> **Note on numbering:** the source site uses bare `2.x` IDs (and `2x-…` slugs) for these HLRs, not `SA02.x`.
>
> **Source-site defect (15 September 2026):** the "High Level Requirements" list at the bottom of the canonical SA02 page shows 2.3 to 2.9 all with the title of 2.2 ("Participant - anonymises a dataset") and all linking to the 2.2 page. The book navigation and the individual HLR pages carry the correct titles, which are the ones mirrored here.
>
> **Status at time of capture (15 September 2026):** every high-level and detailed requirement listed here carries status *Proposed* on the source site.

### Detailed requirements

- [2.1 - Participant - pseudonymises a dataset](sa21-participant-pseudonymises-dataset.md)
- [2.2 - Participant - anonymises a dataset](sa22-participant-anonymises-dataset.md)
- [2.3 - A Participant performs data analytics and data visualisation](sa23-participant-performs-data-analytics-and-data-visualisation.md)
- [2.4 - A Participant performs data quality checks](sa24-participant-performs-data-quality-checks.md)
- [2.5 - A Participant aggregates data](sa25-participant-aggregates-data.md)
- [2.6 - A Participant curates data](sa26-participant-curates-data.md)
- [2.7 - A Participant harvests data](sa27-participant-harvests-data.md)
- [2.8 - A Participant processes datasets in standard formats](sa28-participant-processes-datasets-standard-formats.md)
- [2.9 - A Participant profiles a dataset](sa29-participant-profiles-dataset.md)

## Outcomes

- The _Participant_ used the data standard-format processing services.
- The _Participant_ used the data harvesting services.
- The _Participant_ used the data curation services.
- The _Participant_ used the data aggregation services.
- The _Participant_ used the data pseudonymisation services.
- The _Participant_ used the data anonymisation services.
- The _Participant_ used the data quality check services.
- The _Participant_ performed data analytics activities.
- The _Participant_ used data visualisation capabilities.
- The _Participant_ used data profiling capabilities.
