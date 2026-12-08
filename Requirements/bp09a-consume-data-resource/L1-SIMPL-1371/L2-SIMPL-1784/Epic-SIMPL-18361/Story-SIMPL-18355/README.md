<!--
key: SIMPL-18355
type: Story
summary: Trigger data transfer using eDelivery as a resource sharing method
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-18361]
created: 2025-09-15
updated: 2026-12-01
-->

# SIMPL-18355 - Trigger data transfer using eDelivery as a resource sharing method

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-1371](../../../README.md) (L1) › [SIMPL-1784](../../README.md) (L2) › [SIMPL-18361](../README.md) (Epic) › SIMPL-18355 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Data Provider

**I want to** trigger data transfer using eDelivery via an API

**so that** the Consumer receives the requested data through the eDelivery Network

---

##### **Acceptance Criteria****Given** I am authenticated as a Data Provider with a valid access token

**And** I have a valid payload including recipient details and the data to be sent

**When** I make a POST request to `the API`

**Then** the API returns a response with status `200 Accepted` and the following fields:

`operationId`, `status`, `message`

**Given** I am authenticated as a Data Provider with a valid access token

**And** I am sending an invalid payload

**When** I make a POST request to `the API`

**Then** the API returns an appropriate error code with

**Technical Details**

Create a data plane extension, as it was done for the infrastructure extension \[REDACTED\].

The goal is to trigger the data delivery via eDelivery, using an API \[REDACTED\].

The extension must first retrieve the data address details (`edeliveryTriggerAPI` and `appDataIdentifier`) from the EDC's control plane, in order to build the payload from the consumer's input during the resource request.

**Format of the expected payload:**

| | | | |
| --- | --- | --- | --- |
| **Parameter** | **Type** | **Required** | **Description** |
| accessServiceIdentifier | string | Yes | Identifier of the eDelivery Receiving Party (C3) |
| requestorIdentifier | string | Yes | Final recipient in the eDelivery network (C4) |
| appDataIdentifier | string | Yes | Identifier of the data to be transferred |
| parameters | object | No | Key-value map of additional parameters; supports all valid JSON data types |

**Input parameters:**

| | | |
| --- | --- | --- |
| dateFrom | string | optional |
| dateTo | string | optional |
| format | list or String | optional |
| service | string | optional |
| action | string | optional |

should be combined into a key-value map under the `parameters` field.

The status message should be compiled and returned as part of the transfer process response.

**Response**:

| | | |
| --- | --- | --- |
| **requestId** | string |   |

API Definition:

+[https://ec.europa.eu/digital-building-blocks/code/projects/EDELIVERY/repos/simpl-poc/browse/apps/c1-backend/specs/openapi.yaml](https://deu01.safelinks.protection.outlook.com/?url=https%3A%2F%2Fec.europa.eu%2Fdigital-building-blocks%2Fcode%2Fprojects%2FEDELIVERY%2Frepos%2Fsimpl-poc%2Fbrowse%2Fapps%2Fc1-backend%2Fspecs%2Fopenapi.yaml&data=05%7C02%7CMelanie-Mirjana.Friedrich%40t-systems.com%7C023113d607b34546c6e908de1dda3c52%7Cbde4dffc4b604cf68b04a5eeb25f5c4f%7C0%7C0%7C638981020305944412%7CUnknown%7CTWFpbGZsb3d8eyJFbXB0eU1hcGkiOnRydWUsIlYiOiIwLjAuMDAwMCIsIlAiOiJXaW4zMiIsIkFOIjoiTWFpbCIsIldUIjoyfQ%3D%3D%7C0%7C%7C%7C&sdata=fizfjQlOo4ayLPm%2FRqGSDqmUmI%2F2d40blEbUzgH%2FtIA%3D&reserved=0)+

Open API File:

(attachment: c1_be_openapi.yaml)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18361 - A Provider transfers a data resource to a Consumer via eDelivery](../README.md) (Epic)

