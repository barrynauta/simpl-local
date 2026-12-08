<!--
key: SIMPL-6120
type: Story
summary: Requesting a bundled infra plus service through API (for data visualization)
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
affected_release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-6118]
created: 2024-10-11
updated: 2026-12-01
-->

# SIMPL-6120 - Requesting a bundled infra plus service through API (for data visualization)

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-5395](../../../README.md) (L1) › [SIMPL-5396](../../README.md) (L2) › [SIMPL-6118](../README.md) (Epic) › SIMPL-6120 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

-As a Consumer,-

-I want to request a data visualization service (a bundle of service +infra), to be able to analyze / process a dataset indirectly, when the dataset itself is not directly available to me.-

As a Consumer,

I want to request a data visualization service (a bundle of service +infra),

so that I am able to analyze / process a dataset indirectly, when the dataset itself is not directly available to me.

**Technical Description:**

API to build the request for the EDC Endpoint for Contract Negotiation based on the SD offering found and requested on the search:

Parameters from the SD:

- Consumption Endpoint (Provider EDC endpoint)
- contract definition ID
- Deployment Script ID (optional)
- Provisioning API (optional)
- E-Mail Address to be passed via the connector (optional)
- Any additional parameters described in the swagger: [https://app.swaggerhub.com/apis/eclipse-edc-bot/management-api/0.7.0#/](https://deu01.safelinks.protection.outlook.com/?url=https%3A%2F%2Fapp.swaggerhub.com%2Fapis%2Feclipse-edc-bot%2Fmanagement-api%2F0.7.0%23%2F&data=05%7C02%7CMelanie-Mirjana.Friedrich%40t-systems.com%7C35677209dca744a704e208dcfe67a6e2%7Cbde4dffc4b604cf68b04a5eeb25f5c4f%7C0%7C0%7C638664968329488242%7CUnknown%7CTWFpbGZsb3d8eyJFbXB0eU1hcGkiOnRydWUsIlYiOiIwLjAuMDAwMCIsIlAiOiJXaW4zMiIsIkFOIjoiTWFpbCIsIldUIjoyfQ%3D%3D%7C0%7C%7C%7C&sdata=KWPcJkb5liztifgePzpGe6%2FpPFJx5sgEPZ5kn%2FEcEAo%3D&reserved=0)\
  [**/v2/contractnegotiations**](https://deu01.safelinks.protection.outlook.com/?url=https%3A%2F%2Fapp.swaggerhub.com%2Fapis%2Feclipse-edc-bot%2Fmanagement-api%2F0.7.0%23%2FContract%2520Negotiation%2FinitiateContractNegotiation&data=05%7C02%7CMelanie-Mirjana.Friedrich%40t-systems.com%7C35677209dca744a704e208dcfe67a6e2%7Cbde4dffc4b604cf68b04a5eeb25f5c4f%7C0%7C0%7C638664968329510601%7CUnknown%7CTWFpbGZsb3d8eyJFbXB0eU1hcGkiOnRydWUsIlYiOiIwLjAuMDAwMCIsIlAiOiJXaW4zMiIsIkFOIjoiTWFpbCIsIldUIjoyfQ%3D%3D%7C0%7C%7C%7C&sdata=V57upG%2BqTY9GekACN%2Fkt%2F9RCusa9jhfsRHOX64Mw8qE%3D&reserved=0)

Request is then send to following Endpoint of the EDC COnnector, using the extension provided by Ionos:\[REDACTED\]

[https://app.swaggerhub.com/apis/eclipse-edc-bot/management-api/0.7.0#/](https://deu01.safelinks.protection.outlook.com/?url=https%3A%2F%2Fapp.swaggerhub.com%2Fapis%2Feclipse-edc-bot%2Fmanagement-api%2F0.7.0%23%2F&data=05%7C02%7CMelanie-Mirjana.Friedrich%40t-systems.com%7C35677209dca744a704e208dcfe67a6e2%7Cbde4dffc4b604cf68b04a5eeb25f5c4f%7C0%7C0%7C638664968329488242%7CUnknown%7CTWFpbGZsb3d8eyJFbXB0eU1hcGkiOnRydWUsIlYiOiIwLjAuMDAwMCIsIlAiOiJXaW4zMiIsIkFOIjoiTWFpbCIsIldUIjoyfQ%3D%3D%7C0%7C%7C%7C&sdata=KWPcJkb5liztifgePzpGe6%2FpPFJx5sgEPZ5kn%2FEcEAo%3D&reserved=0)

[**/v2/contractnegotiations**](https://deu01.safelinks.protection.outlook.com/?url=https%3A%2F%2Fapp.swaggerhub.com%2Fapis%2Feclipse-edc-bot%2Fmanagement-api%2F0.7.0%23%2FContract%2520Negotiation%2FinitiateContractNegotiation&data=05%7C02%7CMelanie-Mirjana.Friedrich%40t-systems.com%7C35677209dca744a704e208dcfe67a6e2%7Cbde4dffc4b604cf68b04a5eeb25f5c4f%7C0%7C0%7C638664968329510601%7CUnknown%7CTWFpbGZsb3d8eyJFbXB0eU1hcGkiOnRydWUsIlYiOiIwLjAuMDAwMCIsIlAiOiJXaW4zMiIsIkFOIjoiTWFpbCIsIldUIjoyfQ%3D%3D%7C0%7C%7C%7C&sdata=V57upG%2BqTY9GekACN%2Fkt%2F9RCusa9jhfsRHOX64Mw8qE%3D&reserved=0)

+**Prerequisites**+

- The resource (service) I am requesting should already be published on the catalogue (and registered to the Provider connector) -> \[REDACTED\]
- Custom Asset is enabled -> \[REDACTED\]

+**Acceptance Criteria**+

- The consumer request is passed to the contract negotiation endpoint in the EDC Connector.
- The resulting message indicates success or failure

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6118 - Request a bundle for built-in visualization application](../README.md) (Epic)

