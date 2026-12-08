<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / BP09A: Consumer consumes a data resource from a Provider
</div>

# BP09A - Consumer consumes a data resource from a Provider

> **Requirements:** [BP09A requirements](README.md): the L0 item, its L1 requirements and the full tree.


## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/bp09a-consumer-consumes-data-resource-provider](https://simpl-programme.ec.europa.eu/book-page/bp09a-consumer-consumes-data-resource-provider)

> **See also: [Dynamic view](bp09a-dynamic-view.md)**: sequence diagram showing how this business process executes at runtime, with links to each participating solution.

## Overview

This business process covers the situation where a _Consumer_ has a usage contract for a certain data resource and seeks to consume that data resource from a _Data Provider_. The aim is to facilitate secure, transparent, and contractually governed access to a data resource within a data space, ensuring that both _Data Providers_ and _Consumers_ have clearly defined rights and obligations.

The process involves two basic actions:

1. _Data Providers_ grant _Consumers_ access using various methods (direct download, file transfer, etc.).
2. _Consumers_ request and access the data resource through established channels.

## Actors

- _Data Provider_
- _Consumer_

## Assumptions

None listed.

## Prerequisites

- **Dataspace is configured**: the _Governance Authority_ has configured the catalogue with the corresponding vocabulary and schemas (BP02).
- **Consumer / Data Provider onboarded**: both parties have completed onboarding (BP03A).
- **End-User authenticated & authorised**: the End-User has the appropriate role and permissions (BP03B).
- **Resource description present in the data space catalogue**: published (BP05B) and previously searched (BP06).
- **Usage contract established**: the _Consumer_'s access is governed by contractual terms (BP07).

![BP09A figure 1](media/bp09a-figure-1.png)
*BP09A figure 1: overview diagram*

![BP09A figure 2](media/bp09a-figure-2.png)
*BP09A figure 2: detailed business process diagram*

## Process steps

### Trigger: data resource consumption

The _Consumer_ initiates consumption of a data resource from a _Data Provider_.

### BP09A.01 Request data resource

The _Consumer_ initiates the process by requesting a specific data resource from the _Data Provider_. This request is based on the information found in the data space catalogue, which was previously searched and identified by the _Consumer_.

### BP09A.02 Provide access to the data resource

The _Data Provider_ provides the data resource via various means (e.g. direct download link, file transfer via various existing technologies, etc.), as indicated on the resource description published in the data space catalogue and in the usage contract; accordingly, the data resource can be accessed or downloaded.

### BP09A.03 Access the data resource

The _Consumer_ consumes the data resource via the channel indicated on the resource description.

## High-level requirements

| ID | Title | Issue ID | Canonical source |
|----|-------|----------|------------------|
| 9A.1 | A Consumer requests a data resource. | SIMPL-5395 | [9a1-…](https://simpl-programme.ec.europa.eu/book-page/9a1-consumer-requests-data-resource) |
| 9A.2 | A Provider verifies the consumption access policies of a data resource consumption request. | SIMPL-29381 | [9a2-…](https://simpl-programme.ec.europa.eu/book-page/9a2-provider-verifies-consumption-access-policies-data-resource-consumption-request) |
| 9A.3 | A Provider transfers a data resource to a Consumer. | SIMPL-1371 | [9a3-…](https://simpl-programme.ec.europa.eu/book-page/9a3-provider-transfers-data-resource-consumer) |
| 9A.4 | A Provider verifies the consent status during a data resource consumption request. | SIMPL-30001 | [9a4-…](https://simpl-programme.ec.europa.eu/book-page/9a4-provider-verifies-consent-status-during-data-resource-consumption-request) |

> **Revised on the source site (17 August 2026, captured 15 September 2026).** The previous seven high-level requirements were replaced by four: 9A.1 was updated, 9A.2 (was "Enable and enforce usage policies - Enforcement") now reads "A Provider verifies the consumption access policies of a data resource consumption request", 9A.3 (was "Subscription - Penalties") now reads "A Provider transfers a data resource to a Consumer" and absorbs the former 9A.7, and 9A.4 "A Provider verifies the consent status during a data resource consumption request" is new. The former 9A.4 (subscription - Consumer), 9A.5 (near real-time data), 9A.6 (subscription - Provider) and 9A.7 no longer exist as high-level requirements. Identifiers are reused with different meanings.
>
> **Source-site defects (15 September 2026):** the "High Level Requirements" list at the foot of the canonical BP09A page still shows the old seven entries; the 9A.4 page title carries a stray full stop ("9A.4. - A Provider verifies...").
>
> **Status at time of capture (15 September 2026):** every high-level and detailed requirement listed here carries status *Proposed* on the source site.

### Detailed requirements

- [9A.1 - A Consumer requests a data resource](bp9a1-consumer-requests-data-resource.md)
- [9A.2 - A Provider verifies the consumption access policies of a data resource consumption request](bp9a2-provider-verifies-consumption-access-policies-data-resource-consumption-request.md)
- [9A.3 - A Provider transfers a data resource to a Consumer](bp9a3-provider-transfers-data-resource-consumer.md)
- [9A.4 - A Provider verifies the consent status during a data resource consumption request](bp9a4-provider-verifies-consent-status-during-data-resource-consumption-request.md)

## Outcomes

- **Data resource is consumed**: the _Consumer_ accesses and consumes a data resource provided by a _Data Provider_, following the establishment of appropriate agreements and access policies.
