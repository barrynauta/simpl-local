<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / BP10 - Provider bills Consumer based on resource consumption
</div>

# BP10 - Provider bills Consumer based on resource consumption

> **The process itself** (overview, actors, steps, outcomes) and its requirements are on the [BP10 page](README.md): that text comes from the Jira export and is the newer version. This page keeps only what that page does not have.

## Figures

![BP10 figure 1](media/bp10-figure-1.jpg)
*BP10 figure 1 - detailed level view (source page)*

## Step pages

- [BP03A - Onboarding of a new data space participant](../bp03a-onboarding-participant-providers/business-process.md)
- [BP05B - Provider manages resource descriptions](../bp05b-provider-manages-resource-descriptions/business-process.md)
- [BP07 - Consumer and Provider establish a usage contract](../bp07-establish-usage-contract/business-process.md)
- [BP12B - Single node logging & monitoring](../bp12b-single-node-logging-monitoring/business-process.md)

## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/bp10-provider-bills-consumer-based-resource-consumption](https://simpl-programme.ec.europa.eu/book-page/bp10-provider-bills-consumer-based-resource-consumption)

## Source page metadata

- **Author:** Yevheniia Tkachova
- **Published:** 25 September 2026
- **Status on source site:** not shown on the captured page
- **Snapshot taken:** 25 September 2026

## Source defects observed at capture (25 September 2026)

Recorded so this mirror can be reconciled when the source page is corrected.

1. **BP11 is referenced but does not exist.** Step BP10.05 and the diagram both name BP11 for contract enforcement. The published requirements book has no BP11 page, so the step that enforces the contract points at nothing. Same shape as the BP02E reference that BP14 carried at its capture.
2. **BP10 is missing from the public business processes overview page.** The page exists in the book navigation on [Simpl Requirements](https://simpl-programme.ec.europa.eu/book-page/simpl-requirements) but not on the [overview index](https://simpl-programme.ec.europa.eu/documentation/requirements/business-processes-overview), so it has no published icon. That is why there is no BP10 tile in the parent README.
3. **No changelog entry.** The [requirements changelog](https://simpl-programme.ec.europa.eu/page/requirements-changelog) has no entry for BP10. The most recent entry is 24 September 2026 for the monetisation additions.
4. **Unpadded process references** in the prerequisites on the source page: BP2, BP3A, BP5B, BP7. Normalised here to BP02, BP03A, BP05B, BP07 to match the rest of the book.
5. **Diagram file named B10** rather than BP10, and the caption reads "B10 Detailed level view".
