<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [BP02 - Configuration of data space Governance Authority](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/bp02-configuration-governance-authority?ref_type=heads) / BP02C - Manage resource description schemas
</div>

# BP02C - Manage resource description schemas

> **The process itself** (overview, actors, steps, outcomes) and its requirements are on the [BP02C page](README.md): that text comes from the Jira export and is the newer version. This page keeps only what that page does not have.

## Figures

![BP02C figure 1](media/bp02c-figure-1.png)
*BP02C figure 1*

![BP02C figure 2](media/bp02c-figure-2.png)
*BP02C figure 2*

## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/bp02c-manage-resource-description-schemas](https://simpl-programme.ec.europa.eu/book-page/bp02c-manage-resource-description-schemas)

## Source defects observed at capture (10 September 2026)

Recorded so this mirror can be reconciled when the source pages are corrected.

1. **Step BP02C.05 "Publish the schema" is missing from the source page.** The published sequence runs BP02C.01, .02, .03, .04, .06, .07, skipping .05, even though 2C.6 "publishing a schema" is a high-level requirement. The step is retained in this mirror because the numbering gap makes it clear something was dropped rather than removed on purpose.
2. **The process-step headings are not marked up as headings** on the source page, unlike BP02A. They render as plain body text. The same defect appears in BP14A.03 and BP14B.03.
3. **Every high-level requirement link in this repo was pointing at a legacy `2b*` slug** (for example 2C.1 at `2b10-...`, 2C.2 at `2b3-...`). The site now serves them at `2c1-` to `2c8-`. All eight links were repointed in this pass.
4. **2C.5 was retitled** from "receiving notification about schema validation issues" to "receiving feedback about schema validation issues" (changelog, 17 August 2026). Its detailed requirement 2C.5.1 is inconsistently named on the same page: the body calls it "receiving notification and report", the book navigation calls it "receiving feedback and report".
5. **Words broken by stray spaces:** "res ource descriptions" in the 2C.2 description, "publishing a new resource descriptio n" in 2C.7.1. Normalised here.
6. **The 2C.4 description says "Simpl's default properties"** rather than "Simpl-Open's".
