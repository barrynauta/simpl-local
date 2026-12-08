<!--
key: SIMPL-6113
type: Story
summary: Synchronous data transfer from S3 Storage
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
parents: [SIMPL-2501]
created: 2024-10-11
updated: 2026-12-01
-->

# SIMPL-6113 - Synchronous data transfer from S3 Storage

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-1371](../../../README.md) (L1) › [SIMPL-1784](../../README.md) (L2) › [SIMPL-2501](../README.md) (Epic) › SIMPL-6113 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a data consumer,

I want to use an API to initiate the data transfer from the provider's S3 storage to my S3 storage, for a dataset, initially selected on the catalogue and for which a contract is in place

So that I can access and use the data in my storage

**Assumption: Since we can not integrate the contract management process, as it's not yet developed, we will assume at contract negotiation (Step 1), that consumer and provider have agreed and signed the contract. But we will still run through the process, and in a later stage fill it with the actucal process)**

Confluence link to the Business Process:

\[REDACTED\]

+**Technical details**+

The data provider has the data in a data storage (for the MVP we limit to S3 bucket). The asset is registered at the EDC of the provider, as well as published to the catalogue (\[REDACTED\])

1. Call the endpoint for contract negotiation (**Placeholder)**
2. -Call the endpoint for \[https://github.com/eclipse-edc/Samples/tree/main/transfer/transfer-02-consumer-pull\]-
3. Get the data with the provided authorization

**+Acceptance Criteria+**

- The dataset is transferred from the Provider data storage to the consumer data storage
- Documentation of the E2E Scenario including endpoints.

-**Note: answers to the question for TSI**-

- -which version is currently in use (seems to be 0.8)-
  - -Ionos use 0.7.2-
- -Where to deploy the edc instances for data exchange-
- -dev sync for edc needed-
  - -Masoud, Ovi, Szymon, Paulo Cabrita,-
- -provide example helmchart related to the superset -> \[https://superset.apache.org/docs/installation/kubernetes/\]-

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2501 - API synchronous data transfer](../README.md) (Epic)

