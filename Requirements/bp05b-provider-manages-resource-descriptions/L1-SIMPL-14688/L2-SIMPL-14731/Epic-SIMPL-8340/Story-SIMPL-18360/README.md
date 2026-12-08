<!--
key: SIMPL-18360
type: Story
summary: Create Resource Address Template for eDelivery
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-8340]
created: 2025-09-15
updated: 2026-12-01
-->

# SIMPL-18360 - Create Resource Address Template for eDelivery

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14731](../../README.md) (L2) › [SIMPL-8340](../README.md) (Epic) › SIMPL-18360 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** system or application integrating with SIMPL,

**I want to** use standardized templates for eDelivery resource addresses during both creation (as Resource Source) and consumption (as Resource Destination),

**so that** resource transfers via the eDelivery channel are validated and executed correctly in the SD creation (BP5) and consumption (BP9A) processes.

---

##### **Acceptance Criteria****Given** I am defining a resource address as part of SD creation (BP5) or initiating transfer (BP9A)

**And** I use the template structure for type `eDelivery`

**Then** the system validates that the address includes the required fields based on the context (Source or Destination)

---

##### **Examples****Resource Source Template (used during creation):**

```java
{
     "type": "eDelivery"
     "edeliveryTriggerAPI": "http://simpl-poc/v1/simpl-edelivery-trigger",
     "appDataIdentifier": "simpl-edelivery-poc-01"
}
```

**Field Requirements for Source Address:**

| param | data type | allowed values | optional/mandatory |
| --- | --- | --- | --- |
| type | string | eDelivery | mandatory |
| edeliveryTriggerAPI | URL |   | mandatory |
| appDataIdentifier | string |   | mandatory |

**Resource Destination Template (used during consumption):**

```java
{
    "type": "eDelivery",
    "accessServiceIdentifier": "1",
    "requestorIdentifier": "22",
    "dateFrom": "2002-02-22",
    "dateTo": "2002-02-22",
    "format": "csv",
    "service": "service1",
    "action": "service2"
}
```

**Field Requirements for Destination Address:**

| param | data type | allowed values | optional/mandatory |
| --- | --- | --- | --- |
| type | string | eDelivery | mandatory |
| accessServiceIdentifier | string |   | mandatory |
| requestorIdentifier | string |   | mandatory |
| dateFrom | string |   | optional |
| dateTo | string |   | optional |
| format | list or String |   | optional |
| service | string |   | optional |
| action | string |   | optional |

**Useful Documentation**:

\[REDACTED\]

\[REDACTED\]

\[REDACTED\]

\[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-8340 - A Provider defines the resource source address for resource sharing](../README.md) (Epic)

