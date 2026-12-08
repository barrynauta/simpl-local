<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / SA06 - Governance Authority manages metadata quality rules
</div>

# SA06 - Governance Authority manages metadata quality rules

> **The process itself** (overview, actors, steps, outcomes) and its requirements are on the [SA06 page](README.md): that text comes from the Jira export and is the newer version. This page keeps only what that page does not have.

## Figures

![SA06 figure 1](media/sa06-figure-1.png)
*SA06 figure 1 - metadata quality scoring concepts*

![SA06 figure 2](media/sa06-figure-2.png)
*SA06 figure 2 - detailed supporting activity diagram*

## Step pages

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

## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/sa06-governance-authority-manages-metadata-quality-rules](https://simpl-programme.ec.europa.eu/book-page/sa06-governance-authority-manages-metadata-quality-rules)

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
