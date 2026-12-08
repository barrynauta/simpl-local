<!--
key: SIMPL-2589
type: Story
summary: "UI for Search \"Details\" page"
status: Ready for DG Acceptance
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-25083]
created: 2024-07-05
updated: 2026-12-01
-->

# SIMPL-2589 - UI for Search "Details" page

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-4492](../../../README.md) (L1) › [SIMPL-23885](../../README.md) (L2) › [SIMPL-25083](../README.md) (Epic) › SIMPL-2589 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

##### If the user clicks on the "more details" button of the search UI than another request is send to the new endpoint (\[REDACTED\]) of the catalogue adapter to receive the Self-Description for the Id of the selected self-description (claimsGraphUri e.g., "did:web:registry.gaia-x.eu:DataOffering:QTMn10qegJLiH6i7xWS9QtazbxIcljNk7QNP").

The API should return the JSON of the Self-description. For the first iteration simply shows the JSON.

The box for the search result should extend and show the complete json, the button "More Details" should be replaced with "Less Details" and collapse on click. During the API calls the button is replaced by a loading spinner icon to indicate that work is done.

**Mocks**

\[\[REDACTED\]\]

In section Details Page Mocks

AC:

 # User can see the full self description in full JSON format after clicking on the "more details" button

 # The details are collapsing and uncollapsing after the button has been clicked

 # Check if the data is matching on the BE and FE

 # If data is loading it should be reflected in the FE for the end-user

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25083 - A Consumer consults the full contents of a resource description returned by a search request via UI and API](../README.md) (Epic)

