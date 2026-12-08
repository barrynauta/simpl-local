<!--
key: SIMPL-1250
type: Story
summary: API Advance Search
status: Ready for DG Acceptance
priority: Low
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-25077]
created: 2024-07-02
updated: 2026-12-01
-->

# SIMPL-1250 - API Advance Search

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-23878](../../../README.md) (L1) › [SIMPL-23882](../../README.md) (L2) › [SIMPL-25077](../README.md) (Epic) › SIMPL-1250 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Status:** Needs to have unit tests as AC and reestimate

As data provider user or Consumer user, I want use an API to send a structured query to search within the data catalog, so that I can retrieve the self-descriptions from the application catalog that match the search query.

**Technical Description**

We are using cypher as a query language for retrieving results from the catalogue

Catalogue API Description: \[\[REDACTED\]\] \*\*

In the Query mapper (Adapter for the Catalogue currently in this repo \[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/poc-gaia-edc)\] provide a new endpoint for advanced search.

- The endpoint should take the filled out search terms as json from the frontend (\[REDACTED\])
- The terms are extracted from the json and used to parameterized the Cypher Query
- The Cypher Query is send to the Catalogue using the REST-Endpoint
- The result should be the GeneralServiceProperties-Node of each matched SD (similar to the quick search), that contains the three properties that are required for the search overview page (title, short description and ID)
- If back end (BE) application will filter out two different terms then query should filter out only those records that have both of those terms

**Example JSON**

```java
{
    "simpl:generalServiceProperties": {
        "@type": "simpl:GeneralServiceProperties",
        "simpl:title": "MyTitle"
    },
    "simpl:offeringPrice": {
        "@type": "simpl:OfferingPrice",
        "simpl:price": {
            "op1": "<=",
            "value1": 49.99,
            "op2": ">=",
            "value2": 29.99
         }
    },
    "simpl:providerInformation": {
        "@type": "simpl:ProviderInformation",
        "simpl:provider": "Datahouse Inc"
    }
}
```

**AC:**

- Response should contain only title, description and ID
- The result should find the partial match for string properties
- User can select search items based on vocabulary
- If the search is not valid, the user will get an empty result
  - Additional task will cover the validation Simpl-4290
  -
  -

EDIT: story implementation is done but its not deployed and tested. Its not deployed because of

\[REDACTED\]

therefore it cannot be tested at the moment. it will be tested in next sprint under

\[REDACTED\]

once mentioned bug will be solved

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25077 - The Governance Authority provides resource descriptions matching an advanced search request from own catalogues](../README.md) (Epic)

