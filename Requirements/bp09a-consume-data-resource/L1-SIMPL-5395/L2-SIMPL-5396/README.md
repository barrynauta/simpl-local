<!--
key: SIMPL-5396
type: L2 Requirement
summary: A Consumer submits a request for data consumption
status: Defined
priority: Low
impact_on: Requirements
published: "Yes"
requirement_type: [Functional]
components: [Data Space Connector, Data Transfer]
parents: [SIMPL-5395]
children: [SIMPL-5634, SIMPL-6118, SIMPL-8341]
created: 2024-09-27
updated: 2026-12-01
-->

# SIMPL-5396 - A Consumer submits a request for data consumption

> **Trace:** [BP09A · SIMPL-10772](../../README.md) (L0) › [SIMPL-5395](../README.md) (L1) › SIMPL-5396 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Impact on: **Requirements**

<!-- field: description -->
## Description

Simpl‑Open shall allow a Consumer to initiate a request for data consumption if they have an active usage contract for the data resource with the Provider. The consumption request must contain all information required to process the request. This consists of the following, depending on the scenario:

- Scenario 1: Data resource destination or location where the requested data resource should be delivered
- Scenario 2: Contact information to receive access details
- Scenario 3: Destination information for the delivery of deployment instructions
- Scenario 4: Contact information to receive access details

+Note+: Scenario 2 is covered by BP08 infrastructure consumption and scenario 3 and 4 are covered by BP09B application consumption.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-5395 - A Consumer requests a data resource](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-5634 - A consumer submits a data consumption request via UI and API](Epic-SIMPL-5634/README.md) (Epic)
- 🔗 [SIMPL-6118 - Request a bundle for built-in visualization application](Epic-SIMPL-6118/README.md) (Epic)
- 🔗 [SIMPL-8341 - A Consumer defines the resource destination address for resource sharing](Epic-SIMPL-8341/README.md) (Epic)

