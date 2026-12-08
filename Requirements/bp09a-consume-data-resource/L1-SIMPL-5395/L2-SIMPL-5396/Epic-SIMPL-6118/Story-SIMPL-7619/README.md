<!--
key: SIMPL-7619
type: Story
summary: Request a bundle resource using the infra extension
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-6118]
created: 2024-11-21
updated: 2026-12-01
-->

# SIMPL-7619 - Request a bundle resource using the infra extension

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-5395](../../../README.md) (L1) › [SIMPL-5396](../../README.md) (L2) › [SIMPL-6118](../README.md) (Epic) › SIMPL-7619 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a consumer

I want to request a bundle resource from the data provider

so that the data provider starts the resource provision process.

---

**Technical Description:**

Prerequiste steps:

- start the regular contract negotiation
- Check Status of contract negotiation based on contract agreement ID until it's finalised

After finalized contract negotiation the following steps need to be implemented:

- **Start Push Transfer** from the Frontend
  - Contract ID (from API)
  - E-Mail adress via Frontend
  - Example Payload for requesting the Push Transfer:

```java
{
    "@context":{
        "edc":"https://w3id.org/edc/v0.0.1/ns/"
    },
    "connectorId":"provider",
    "counterPartyAddress":"http://localhost:8282/protocol",
    "contractId":"3186afb5-7b10-4665-b07b-233f5665eb98",
    "protocol":"dataspace-protocol-http",
    "transferType": "Infrastructure-PUSH",
    "dataDestination":{
        "type":"Infrastructure",
        "consumerEmail": "[REDACTED]"
    }
}
```

-
  - Receive Status Message of the Push Transfer (Success or Failure) show a message on the Frontend that the Consumer will receive an E-Mai with the Credentials.
  - The consumer will receive an E-Mail with the Credentials to access the Bundle Resource

\[REDACTED\]

Sequence diagram: \[REDACTED\]

Repo, Sequence Diagram & ReadMe: \[https://github.com/Digital-Ecosystems/edc-simpl-infrastructure?tab=readme-ov-file#diagrams\]

---

**Prerequisites**

Bundle resource has already been searched and selected.

---

**Acceptance Criteria**

- After the contract negotiation has ben finalised, the consumer can start the infra provisioning process
- The consumer can enter an E-Mail address where the credentials need to be delivered to
- The request is sent to the provisioning API and the status of the request is successful

---

**Frontend Implementation**

SIMPL-6778 UI for requesting a resource via the search client

---

**Backend Implementation**

SIMPL-6120 Requesting a bundled infra plus service through API (for data visualization)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6118 - Request a bundle for built-in visualization application](../README.md) (Epic)

