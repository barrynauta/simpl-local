<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [BP09B - Consumer consumes an application resource from a Provider](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/bp09b-consume-application-resource?ref_type=heads)
</div>

# BP09B - Consumer consumes an application resource from a Provider

> **Requirements:** [BP09B requirements](README.md): the L0 item, its L1 requirements and the full tree.


## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/bp09b-consumer-consumes-application-resource-provider](https://simpl-programme.ec.europa.eu/book-page/bp09b-consumer-consumes-application-resource-provider)

> **Captured 15 September 2026.** The source page was renamed from "Consumer receives a data processing service on a data resource via an application" to "Consumer consumes an application resource from a Provider" and rewritten around four application-sharing scenarios (requirements changelog 17 Aug 2026; page revised 8 Sep 2026). The process grows from five to eight steps and the six high-level requirements are all new in content, so every 9B.x identifier denotes a different requirement than in the December 2025 capture. This folder was renamed from `bp09b-consume-data-via-application` to match.

## Overview

This business process covers the situation where an _Application Consumer_ has a usage contract for a certain application resource and seeks to access that application resource from the _Application Provider_, either within the same data space or from a federated data space. The aim is to facilitate secure, transparent and contractually governed access to an application resource within a data space, ensuring that both _Application Providers_ and _Application Consumers_ have clearly defined rights and obligations. The consumption of an application resource can follow four scenarios:

- **Scenario 1, code transfer**: the application code is transferred directly from the _Application Provider_ to the _Application Consumer_, who executes it in their own environment or uses it for other purposes (for example by integrating it into one of their components).
- **Scenario 2, application bundled with the provisioning of infrastructure**: the application is made available in a pre-packaged processing bundle that includes application and infrastructure, pre-configured by the _Application Provider_. This corresponds to BP08, where the post-configuration of the infrastructure includes the deployment of the application resource.
- **Scenario 3, deployment on infrastructure from an Infrastructure Provider or on local or cloud infrastructure**: the _Application Consumer_ deploys the application on on-premises or cloud infrastructure, or on infrastructure previously acquired from an _Infrastructure Provider_.
- **Scenario 4, access to Application-as-a-Service**: the _Application Consumer_ requests access to a managed service from the _Application Provider_ through the application catalogue.

Scenarios 2 and 4 make the application available in an environment controlled by the _Application Provider_, which allows them to control and monitor the usage of the application resource. For scenarios 2 and 3 the monitoring functionalities of Simpl-Open can be used. With code transfer (scenario 1) or deployment on local infrastructure, controlling or monitoring the usage is not supported since the application resource is transferred to the _Application Consumer_; these scenarios suit open-source applications, where the _Application Provider_ accepts that the _Application Consumer_ will run, modify and control the application independently.

It includes the following main steps:

- **Request application resource**: the _Application Consumer_ initiates the process by requesting a specific application resource from the _Application Provider_, based on information previously identified either in the local application catalogue or through federated cross-data-space catalogue search.
- **Provide access to the application resource**: the _Application Provider_ provides the _Consumer_ with the credentials and configurations to access and/or deploy the application.

## Actors

- _Application Provider_
- _Application Consumer_

## Assumptions

For scenario 3:

- The _Application Consumer_ must have an application deployer component capable of reaching the target execution environment to perform the application deployment instructions, including in federated scenarios where the deployment instructions originate from a federated data space.

## Prerequisites

For all scenarios:

- **Data space is configured**: the _Governance Authority_ has configured the catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses and other foundational components (BP02).
- **Application Consumer / Application Provider onboarded**: both must have completed the onboarding process (BP03A).
- **End User authenticated & authorised**: the End User is authenticated and has the appropriate role and permissions (BP03B).
- **Resource description is present in the data space catalogue**: the application resource is published in the application catalogue including its possible scenarios for application sharing (BP05B).
- **Resource is selected in the data space catalogue**: the application resource can be found by the _Application Consumer_ in the application catalogue (BP06).
- **Usage contract established for the application resource**: a usage contract for the application resource is in place (BP07).
- **For consumption from a federated catalogue**: federation is configured through Tier 2 federation and identity attribute mapping (BP02D); federated cross-data-space catalogue search is configured between directly federated data spaces (BP06, R25); the application resource description is published in a federated data space catalogue and discoverable according to the configured federation relationships and access policies; the usage contract is established across the federated data spaces through BP07.

Additionally for scenario 2:

- **Resource description is present in the data space catalogue**: the publication of the application resource includes a reference to the deployment script and post-provisioning with the deployment of the application and the infrastructure (BP05B).

Additionally for scenario 3:

- **Resource description is present in the data space catalogue**: the publication of the application resource includes the requirements for the runtime environment needed to use the application and the application deployment instructions (BP05B).

There are no additional prerequisites for scenarios 1 and 4.

![BP09B figure 1](media/bp09b-figure-1.png)
*BP09B figure 1 - overview diagram*

![BP09B figure 2](media/bp09b-figure-2.png)
*BP09B figure 2 - detailed business process diagram (source page, 8 September 2026 revision)*

## Process steps

### Trigger - application resource consumption

The _Application Consumer_ initiates the process to consume an application resource from an _Application Provider_, either within the same data space or from a federated data space.

### BP09B.01 Request an application resource

The _Application Consumer_ selects an application either from the local application catalogue or from a federated data space catalogue. Depending on the scenario for application sharing, the _Application Consumer_:

- **Scenario 1**: specifies the contact information for providing credentials or connection details so that the application code can be accessed;
- **Scenario 2**: specifies the contact information (such as an email address) where notifications related to the provisioning process and the application access information should be delivered;
- **Scenario 3**: specifies the destination (endpoints and access credentials) so that the application deployment instructions can be made available;
- **Scenario 4**: specifies the contact information for providing credentials or connection details so that the managed service can be accessed.

### BP09B.02 Verify access policies

The _Application Provider_ verifies whether the _Consumer_ complies with the consumption access policies. The _Consumer_ is notified of non-compliance with access policies.

### Scenarios 1 and 4: access to application code or managed service

#### BP09B.03 Provide access to the application resource

The _Application Provider_ provides access to the application code or managed service by providing the required credentials and connection details to the _Application Consumer_ (for application code: a git access token or similar; for hosted services: service URL, API key or equivalent), regardless of whether the _Application Consumer_ belongs to the same data space or to a federated data space.

### Scenario 2: application bundled with the provisioning of infrastructure

#### BP09B.04 Provision the infrastructure resource bundled with the application resource (BP08)

The _Application Provider_ provisions the infrastructure and then deploys the application on that provisioned infrastructure. The deployment occurs automatically via the infrastructure provisioning mechanism and the deployment script linked to the resource description:

- the _Application Provider_ provisions the infrastructure resource (BP08.03);
- the _Application Provider_ performs the post-configuration process, which includes the deployment of the application resource (BP08.04);
- the _Application Provider_ provides access to the infrastructure resource by providing the required credentials and connection details to the _Application Consumer_ (BP08.05).

### Scenario 3: deployment on infrastructure from an Infrastructure Provider or local infrastructure

#### BP09B.05 Prepare and provide the application deployment instructions

The _Application Provider_ prepares and configures the application deployment instructions and provides the selected set to the _Application Consumer_. The instructions are made available pre-configured; some of the configured variables are placeholders to be completed by the _Application Consumer_, so that they retain full control over sensitive information.

#### BP09B.06 Finalise the preparation of the application deployment instructions

The _Application Consumer_ finalises the preparation of the application deployment instructions by setting the placeholder variables not provided in the previous step, injecting sensitive credentials (for example database passwords, API tokens) and customising runtime parameters.

#### BP09B.07 Perform the steps from the application deployment instructions

The _Application Consumer_ performs the steps from the application deployment instructions so that the application resource can be consumed on their target runtime environment.

### BP09B.08 Access the application resource

The _Application Consumer_ consumes the application resource via the channel indicated on the resource description, either within the same data space or across federated data spaces according to the configured federation relationships.

> **Source-site note:** step BP09B.05 refers to "placeholder variables that need to be completed by the Application Consumer (Step BP09B.05)" and BP09B.06 to "placeholder variables that were not provided in step BP09B.04"; both cross-references are off by one on the canonical page (they mean BP09B.06 and BP09B.05 respectively). Mirrored here with the intended references.

## High-level requirements

| ID | Title | Issue ID | Canonical source |
|----|-------|----------|------------------|
| 9B.1 | A Consumer requests an application resource. | SIMPL-25292 | [9b1-…](https://simpl-programme.ec.europa.eu/book-page/9b1-consumer-requests-application-resource) |
| 9B.2 | A Provider verifies the consumption access policies of an application resource consumption request. | SIMPL-1368 | [9b2-…](https://simpl-programme.ec.europa.eu/book-page/9b2-provider-verifies-consumption-access-policies-application-resource-consumption) |
| 9B.3 | A Provider provides access to the application resource. | SIMPL-25298 | [-…](https://simpl-programme.ec.europa.eu/book-page/-9b8-provider-provides-access-application-resource) |
| 9B.4 | A Provider provides the application deployment instructions. | SIMPL-25301 | [-…](https://simpl-programme.ec.europa.eu/book-page/-9b9-provider-provides-application-deployment-instructions) |
| 9B.5 | A Consumer finalises the preparation of the application deployment instructions. | SIMPL-25303 | [-…](https://simpl-programme.ec.europa.eu/book-page/-9b10-consumer-finalises-preparation-application-deployment-instructions) |
| 9B.6 | A Consumer performs the steps from the application deployment instructions. | SIMPL-25305 | [9b11-…](https://simpl-programme.ec.europa.eu/book-page/9b11-consumer-performs-steps-application-deployment-instructions) |

> **Renamed and rewritten on the source site (17 August and 8 September 2026).** The previous 9B.1 to 9B.6 (built-in processing tools, processing initiation, result storage, processing results, dataset copy, VM provisioning) no longer exist; the six identifiers are reused for the application-consumption requirements above.
>
> **Source-site defects (15 September 2026):** the detailed-requirement pages under 9B.1, 9B.3, 9B.5 and 9B.6 are published at slugs prefixed `pending-` and numbered from an earlier draft (`pending-9b71-…`, `pending-9b81-…`, `pending-9b101-…`, `pending-9b111-…`); the 9B.6.1 entry on the 9B.6 page has an empty title. The business-processes overview page on the site still links the old BP09B slug.
>
> **Status at time of capture (15 September 2026):** every high-level and detailed requirement listed here carries status *Proposed* on the source site.

### Detailed requirements

- [9B.1 - A Consumer requests an application resource](bp9b1-consumer-requests-application-resource.md)
- [9B.2 - A Provider verifies the consumption access policies of an application resource consumption request](bp9b2-provider-verifies-consumption-access-policies-application-resource-consumption.md)
- [9B.3 - A Provider provides access to the application resource](bp9b3-provider-provides-access-application-resource.md)
- [9B.4 - A Provider provides the application deployment instructions](bp9b4-provider-provides-application-deployment-instructions.md)
- [9B.5 - A Consumer finalises the preparation of the application deployment instructions](bp9b5-consumer-finalises-preparation-application-deployment-instructions.md)
- [9B.6 - A Consumer performs the steps from the application deployment instructions](bp9b6-consumer-performs-steps-application-deployment-instructions.md)

## Outcomes

- **Application resource is consumed**: the _Application Consumer_ accesses and consumes an application resource provided by the _Application Provider_, either within the same data space or across federated data spaces according to the configured federation relationships, following the policies from the established usage contract.
