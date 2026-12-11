<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [BP08 - Consumer consumes an infrastructure resource from a Provider](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/bp08-consume-infrastructure-resource?ref_type=heads) / 8.3 - Mechanisms to configure and provision infrastructure resources
</div>

# 8.3 - Mechanisms to configure and provision infrastructure resources

## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/83-mechanisms-configure-and-provision-infrastructure-resources](https://simpl-programme.ec.europa.eu/book-page/83-mechanisms-configure-and-provision-infrastructure-resources)

## Description

Simpl shall provide the mechanisms to be able to automatically configure and provision infrastructure resources (such as VMs) in multiple cloud providers. These mechanisms shall be parameterisable and easily configurable by any infrastructure provider and consumer.

Issue ID: SIMPL-1385. Status at time of capture (15 September 2026): Proposed.
## Detailed Requirements

- **8.3.1 - Integration with Cloud APIs through Crossplane**: Simpl shall implement an integration mechanism with crossplane providers where: Infrastructure Providers and Consumers, and application providers can use crossplane providers to automate VM provisioning on supported clouds; Infrastructure Providers and Consumers, and application providers can schedule and scale VMs; Infrastructure Providers and Consumers, and application providers can handle VM lifecycles, from creation to decommissioning, with crossplane. (SIMPL-1789) [Details](https://simpl-programme.ec.europa.eu/book-page/841-integration-cloud-apis-through-crossplane)
- **8.3.2 - Template and Policy Engine**: Simpl shall provide a template and policy engine through a User Interface where: Infrastructure Provider and Consumers can define standard VM provisioning configurations; Infrastructure Providers and Consumers can set and manage VM setup policies; Infrastructure Providers and Consumers can deploy VMs using predefined templates; Infrastructure Providers and Consumers can modify templates and policies as needed. (SIMPL-1788) [Details](https://simpl-programme.ec.europa.eu/book-page/842-template-and-policy-engine)
