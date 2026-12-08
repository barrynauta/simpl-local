<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / BP08: Consumer consumes an infrastructure resource from a Provider
</div>

# BP08 - Consumer consumes an infrastructure resource from a Provider

> **Requirements:** [BP08 requirements](README.md): the L0 item, its L1 requirements and the full tree.


## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/bp08-consumer-consumes-infrastructure-resource-provider](https://simpl-programme.ec.europa.eu/book-page/bp08-consumer-consumes-infrastructure-resource-provider)

> **See also: [Dynamic view](bp08-dynamic-view.md)**: sequence diagram showing how this business process executes at runtime, with links to each participating solution.

## Overview

This process enables a _Consumer_ with a usage contract to access infrastructure resources from a _Provider_. The objective is to provide secure, transparent, and contractually governed access to an infrastructure resource within a data space, ensuring that both the Infrastructure _Provider_ and _Consumer_ have clearly defined rights and obligations.

It includes the following main steps:

- **Request infrastructure resource**: the _Consumer_ requests the resource from the _Provider_.
- **Provision infrastructure resource**: the _Provider_ provisions and configures the resource in a dedicated environment.
- **Provide access to infrastructure resource**: the _Provider_ applies access controls and delivers credentials.

## Actors

- _Infrastructure Provider_
- _Consumer_

## Assumptions

- The Infrastructure _Provider_ has its services available and running.
- The _Consumer_ understands the available infrastructure resources and knows how to use them.

## Prerequisites

- **Data space is configured**: the _Governance Authority_ has configured the data space with vocabulary, schemas, and resource descriptions (BP02).
- **Both Consumer and Infrastructure Provider onboarded** (BP03A).
- **End-User authenticated & authorised**: the End-User is authenticated with the appropriate role and permissions (BP03B).
- **Resource description published in the catalogue**: the _Consumer_ has searched and found it (BP05B and BP06).

![BP08 figure 1](media/bp08-figure-1.png)
*BP08 figure 1: overview diagram*

![BP08 figure 2](media/bp08-figure-2.png)
*BP08 figure 2: detailed diagram*

## Process steps

### Trigger: infrastructure resource consumption

The _Consumer_ initiates the consumption process.

### BP08.01 Request infrastructure resource

The _Consumer_ requests the infrastructure resource from the Infrastructure _Provider_.

### BP08.02 Provision infrastructure resource

The Infrastructure _Provider_ provisions and configures the infrastructure resource for a dedicated environment specific for the _Consumer_.

### BP08.03 Post configuration

If the deployment script contains any part for the post-configuration process: such as deployment of applications or loading datasets or images: the Infrastructure _Provider_ performs the necessary actions in the post-configuration phase.

### BP08.04 Provide access to the infrastructure resource

The _Provider_ configures and applies usage and access policies based on the usage contract, and provides the _Consumer_ with the right access credentials.

### BP08.05 Access the infrastructure resource

The _Consumer_ consumes the resource until decommissioning.

### BP08.06 Remediate errors and notify Consumer

If during the provisioning or post-configuration process an error occurs, both the _Consumer_ and the Infrastructure _Provider_ are informed through a notification.

## High-level requirements

| ID | Title | Issue ID | Canonical source |
|----|-------|----------|------------------|
| 8.1 | Requesting a resource (app/data/infrastructure). | SIMPL-6098 | [81-…](https://simpl-programme.ec.europa.eu/book-page/81-requesting-resource-appdatainfrastructure) |
| 8.2 | Using infrastructure from a provider - Consumer Monitoring. | SIMPL-1390 | [82-…](https://simpl-programme.ec.europa.eu/book-page/82-using-infrastructure-provider-consumer-monitoring) |
| 8.2 (dup.) | Using infrastructure from a provider - Connectivity. | SIMPL-1388 | [82-…](https://simpl-programme.ec.europa.eu/book-page/82-using-infrastructure-provider-connectivity) |
| 8.3 | Mechanisms to configure and provision infrastructure resources. | SIMPL-1385 | [83-…](https://simpl-programme.ec.europa.eu/book-page/83-mechanisms-configure-and-provision-infrastructure-resources) |
| 8.4 | Orchestration across multiple cloud and edge service providers. | SIMPL-1384 | [84-…](https://simpl-programme.ec.europa.eu/book-page/84-orchestration-across-multiple-cloud-and-edge-service-providers) |
| 8.5 | Using infrastructure from a provider - Credential Management. | SIMPL-1387 | [85-…](https://simpl-programme.ec.europa.eu/book-page/85-using-infrastructure-provider-credential-management) |
| 8.6 | Using infrastructure from a provider - IAM. | SIMPL-1386 | [86-…](https://simpl-programme.ec.europa.eu/book-page/86-using-infrastructure-provider-iam) |
| 8.8 | Catalogue of services. | SIMPL-1380 | [88-…](https://simpl-programme.ec.europa.eu/book-page/88-catalogue-services) |

> **Renumbered on the source site (captured 15 September 2026).** Compared with the December 2025 capture: the former 8.3 "Connectivity" is now published as a second 8.2 (see defect below); the former 8.4 "Mechanisms to configure and provision infrastructure resources" is now 8.3; 8.4 "Orchestration across multiple cloud and edge service providers" arrived from BP13 (former 13.2, with its two detailed requirements); the former 8.7 "Mechanisms to configure and provision VMs" no longer exists; there is no 8.7 on the site and 8.8 keeps its number.
>
> **Source-site defects (15 September 2026):** two high-level requirement pages carry the identifier 8.2 (Consumer Monitoring at `82-using-infrastructure-provider-consumer-monitoring`, Connectivity at `82-using-infrastructure-provider-connectivity`); the 8.5 page has no Description heading; the old BP13 detail pages 13.2.1 and 13.2.2 still sit in the book navigation between 8.4 and 8.5.
>
> **Status at time of capture (15 September 2026):** every high-level and detailed requirement listed here carries status *Proposed* on the source site.

### Detailed requirements

- [8.1 - Requesting a resource (app/data/infrastructure)](bp81-requesting-resource-appdatainfrastructure.md)
- [8.2 - Using infrastructure from a provider - Consumer Monitoring](bp82-using-infrastructure-provider-consumer-monitoring.md)
- [8.2 - Using infrastructure from a provider - Connectivity](bp82b-using-infrastructure-provider-connectivity.md)
- [8.3 - Mechanisms to configure and provision infrastructure resources](bp83-mechanisms-configure-and-provision-infrastructure-resources.md)
- [8.4 - Orchestration across multiple cloud and edge service providers](bp84-orchestration-across-multiple-cloud-and-edge-service-providers.md)
- [8.5 - Using infrastructure from a provider - Credential Management](bp85-using-infrastructure-provider-credential-management.md)
- [8.6 - Using infrastructure from a provider - IAM](bp86-using-infrastructure-provider-iam.md)
- [8.8 - Catalogue of services](bp88-catalogue-services.md)

## Outcomes

- The _Consumer_ can consume the infrastructure resource based on the usage contract details, including the access policies and decommissioning terms and conditions.
