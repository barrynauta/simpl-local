<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / SA06 - Governance Authority manages metadata quality rules
</div>

# SA06 - Governance Authority manages metadata quality rules

> **Requirements:** [SA06 requirements](README.md): the L0 item, its L1 requirements and the full tree.


## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/sa06-governance-authority-manages-metadata-quality-rules](https://simpl-programme.ec.europa.eu/book-page/sa06-governance-authority-manages-metadata-quality-rules)

## Overview

This supporting activity covers the management of metadata quality rules and related governance rules, which supports the management of resource descriptions (BP05B). When a _Provider_ creates or updates resource descriptions, they will receive insights in the quality of the metadata they provided and only high quality resource descriptions are accepted for publication. Upon the search of resources (BP06), _Consumers_ are supported by receiving insights in the quality of the metadata of the found resources and by giving them the opportunity to filter search results based on quality scores.

Core concepts metadata quality management:

- Metadata quality rules are defined based on the values of the properties of a resource description and the outcome is a **quality score**;
- Metadata quality rules are linked to **metadata quality dimensions** (e.g. accuracy, completeness, timeliness, availability);
- Each metadata quality dimension can consist of multiple metadata quality rules. The metadata quality rules are **combined** with a weighted sum to determine the **dimension quality score**;
- The **metadata quality overall score** is determined by combining the metadata quality dimension scores using a weighted sum;
- The _Governance Authority_ can define a **metadata quality classification** (e.g. Poor, Medium, Good) to label the level of quality for a specific **metadata quality dimension**;
- The metadata quality classification is determined based on quality score ranges (e.g. Poor: 0-40%, Medium: 40-60%, Good: 60-100%). The _Governance Authority_ can configure the score ranges per **metadata quality classification**;
- The _Governance Authority_ can define a **metadata quality threshold** for each metadata quality dimension. If the dimension quality score is lower than the metadata quality threshold, the publication of the resource description is **rejected**.

![SA06 figure 1](media/sa06-figure-1.png)
*SA06 figure 1 - metadata quality scoring concepts*

Simpl-Open supports the _Governance Authority_ in the management of metadata quality rules by allowing them to:

- Create, update or delete metadata quality rules.
- Create, update, or delete metadata quality governance rules such as quality dimensions, quality calculation weights, quality score ranges, and quality thresholds.

Simpl-Open supports all _Participants_ in their understanding of the metadata quality scores by allowing them to:

- Consult the available metadata quality rules and related governance rules.
- Be notified in the event of changes to the metadata quality rules and related governance rules.

## Actors

- _Governance Authority_ - management of metadata quality rules and related governance rules.
- _All Participants_ - consultation of metadata quality rules and related governance rules, and notifications about changes of those rules.

## Assumptions

None.

## Prerequisites

- **Data space is configured** - the _Governance Authority_ has configured the data space catalogue with the corresponding vocabulary and schemas to have the general structure of a resource description, contract clauses, and other vital components ([BP02](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/blob/main/bp02-configuration-governance-authority/README.md)).

![SA06 figure 2](media/sa06-figure-2.png)
*SA06 figure 2 - detailed supporting activity diagram*

## Process steps

### Trigger - metadata quality management

The _Governance Authority_ consults their current metadata quality rules and related governance rules and decides whether to create a new metadata quality or metadata quality governance rule, to update an existing metadata quality or metadata quality governance rule, or to delete an existing rule. This initiates the management of metadata quality.

### Manage metadata quality rules

#### SA06.01 Create a metadata quality rule

The _Governance Authority_ creates a new metadata quality rule by:

- Defining the logic that determines the quality score based on the evaluation of the values of the properties from the resource description (e.g. the quality score for the dimension completeness is determined by evaluating the amount of optional properties that the _Provider_ has submitted);
- Linking the metadata quality rule to a metadata quality dimension;
- Adding a quality calculation weight for calculating the dimension quality score.

#### SA06.02 Update a metadata quality rule

The _Governance Authority_ updates a selected metadata quality rule by updating:

- The logic that determines the quality score;
- The link to the metadata quality dimension;
- The quality calculation weight for calculating the dimension quality score.

#### SA06.03 Delete a metadata quality rule

The _Governance Authority_ deletes a selected metadata quality rule.

### Manage metadata quality governance rules

#### SA06.04 Create a metadata quality governance rule

The _Governance Authority_ creates a new metadata quality governance rule:

- Create a new metadata quality dimension, including the quality calculation weight for calculating the metadata quality overall score;
- Create a new metadata quality classification for the metadata quality overall score;
- Create a new metadata quality classification for a specific quality dimension;
- Create a new quality score range for the metadata quality overall score;
- Create a new quality score range for a specific quality classification;
- Create a new metadata quality threshold.

#### SA06.05 Update a metadata quality governance rule

The _Governance Authority_ updates a selected metadata quality governance rule.

#### SA06.06 Delete a metadata quality governance rule

The _Governance Authority_ deletes a selected metadata quality governance rule.

### Overarching

#### SA06.07 Calculate and store the metadata quality scores and classifications

The _Governance Authority_ calculates and stores the following metadata quality scores and classifications when the underlying metadata quality rules or metadata quality governance rules are changed:

- The metadata quality score for each dimension;
- The metadata quality classification for each dimension;
- The metadata quality overall score;
- The metadata quality classification for the metadata quality overall score.

#### SA06.08 Notify all Participants about changes to metadata quality and metadata quality governance rules

The _Governance Authority_ notifies all _Participants_ about changes to metadata quality and metadata quality governance rules so that they can check the updated quality scores of the resources they published or consumed.

## High-level requirements

| ID | Title | Issue ID | Canonical source |
|----|-------|----------|------------------|
| 6.1 | A Participant consults metadata quality information. | SIMPL-24082 | [61-…](https://simpl-programme.ec.europa.eu/book-page/61-participant-consults-metadata-quality-information) |
| 6.2 | A Participant consults metadata quality scores. | SIMPL-24083 | [62-…](https://simpl-programme.ec.europa.eu/book-page/62-participant-consults-metadata-quality-scores) |
| 6.3 | The Governance Authority creates a metadata quality rule. | SIMPL-24084 | [63-…](https://simpl-programme.ec.europa.eu/book-page/63-governance-authority-creates-metadata-quality-rule) |
| 6.4 | The Governance Authority updates a metadata quality governance rule. | SIMPL-24088 | [64-…](https://simpl-programme.ec.europa.eu/book-page/64-governance-authority-updates-metadata-quality-governance-rule) |
| 6.5 | The Governance Authority deletes a metadata quality rule. | SIMPL-24086 | [65-…](https://simpl-programme.ec.europa.eu/book-page/65-governance-authority-deletes-metadata-quality-rule) |
| 6.6 | The Governance Authority creates a metadata quality governance rule. | SIMPL-24087 | [66-…](https://simpl-programme.ec.europa.eu/book-page/66-governance-authority-creates-metadata-quality-governance-rule) |
| 6.7 | The Governance Authority updates a metadata quality rule. | SIMPL-24085 | [67-…](https://simpl-programme.ec.europa.eu/book-page/67-governance-authority-updates-metadata-quality-rule) |
| 6.8 | The Governance Authority deletes a metadata quality governance rule. | SIMPL-24089 | [68-…](https://simpl-programme.ec.europa.eu/book-page/68-governance-authority-deletes-metadata-quality-governance-rule) |
| 6.9 | The Governance Authority calculates and stores the metadata quality scores and classifications. | SIMPL-24090 | [69-…](https://simpl-programme.ec.europa.eu/book-page/69-governance-authority-calculates-and-stores-metadata-quality-scores-and-classifications) |
| 6.10 | The Governance Authority notifies all Participants about changes to metadata quality and governance rules. | SIMPL-24091 | [610-…](https://simpl-programme.ec.europa.eu/book-page/610-governance-authority-notifies-all-participants-about-changes-metadata-quality-and) |

> **Note on numbering:** the source site uses bare `6.x` IDs (and `6x-…` slugs) for these HLRs, not `SA06.x`.

> **Status at time of capture (8 September 2026):** all SA06 high-level and detailed requirements carry status *Proposed* on the source site (Jira SIMPL-24082 to SIMPL-24104).

### Detailed requirements

- [6.1 - A Participant consults metadata quality information](sa61-participant-consults-metadata-quality-information.md)
- [6.2 - A Participant consults metadata quality scores](sa62-participant-consults-metadata-quality-scores.md)
- [6.3 - The Governance Authority creates a metadata quality rule](sa63-governance-authority-creates-metadata-quality-rule.md)
- [6.4 - The Governance Authority updates a metadata quality governance rule](sa64-governance-authority-updates-metadata-quality-governance-rule.md)
- [6.5 - The Governance Authority deletes a metadata quality rule](sa65-governance-authority-deletes-metadata-quality-rule.md)
- [6.6 - The Governance Authority creates a metadata quality governance rule](sa66-governance-authority-creates-metadata-quality-governance-rule.md)
- [6.7 - The Governance Authority updates a metadata quality rule](sa67-governance-authority-updates-metadata-quality-rule.md)
- [6.8 - The Governance Authority deletes a metadata quality governance rule](sa68-governance-authority-deletes-metadata-quality-governance-rule.md)
- [6.9 - The Governance Authority calculates and stores the metadata quality scores and classifications](sa69-governance-authority-calculates-and-stores-metadata-quality-scores-and-classifications.md)
- [6.10 - The Governance Authority notifies all Participants about changes to metadata quality and governance rules](sa610-governance-authority-notifies-all-participants-about-changes-metadata-quality-and.md)

## Outcomes

- **Metadata quality rules defined, updated, or deleted** - the _Governance Authority_ has created, updated, or deleted metadata quality rules, and _Participants_ have been notified.
- **Metadata quality governance rules defined, updated, or deleted** - the _Governance Authority_ has created, updated, or deleted metadata quality governance rules, and _Participants_ have been notified.

## Related

- [BP05B - Provider manages resource descriptions](../bp05b-provider-manages-resource-descriptions/business-process.md) - quality scores are produced when a resource description is created or updated, and a dimension score below the threshold rejects publication.
- [BP06 - Consumer searches resources in data space catalogues](../bp06-consumer-searches-resources/business-process.md) - quality scores are surfaced in search results and can be used as a filter.
- [BP02 - Configuration of data space Governance Authority](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/blob/main/bp02-configuration-governance-authority/README.md) - the catalogue, vocabulary and schemas this activity depends on are configured there.

## Source defects observed at capture (8 September 2026)

Recorded so this mirror can be reconciled when the source page is corrected. The text above follows the source wording except where noted.

1. **HLR numbering does not follow the Jira sequence.** The Jira issues run in a clean order (24084 create rule, 24085 update rule, 24086 delete rule, 24087 create governance rule, 24088 update governance rule, 24089 delete governance rule), but the published `6.x` numbers pair them as 6.3/6.7/6.5 and 6.6/6.4/6.8. Effectively 6.4 and 6.7 are swapped relative to Jira.
2. **The 6.5 page carries the wrong heading.** Its `<h1>` reads `6.1 - The Governance Authority deletes a metadata quality rule`; the browser title and the parent page both say 6.5.
3. **SIMPL-24102 has no published page.** The detailed requirements run 24092 to 24101, then 24103 and 24104. One detailed requirement in the range is missing from the site.
4. **Broken bullet list in step SA06.02.** The source reads "updates a selected metadata quality rule by updating: / that determines the quality score;" - the opening words of the first bullet are lost. Reconstructed here from the matching wording in DR 6.7.1.
5. **Typos in source text**, reproduced as corrected here: `via UI or AP` for API (6.3.1, 6.4.1, 6.7.1), `Simpl-Simpl-Open` (6.1.2 bullet on the 6.1 page), `and and related governance rules` (overview), `linked to a each dimension` (6.2.2), `a specific associated with a specific quality classification` (6.1.2).
