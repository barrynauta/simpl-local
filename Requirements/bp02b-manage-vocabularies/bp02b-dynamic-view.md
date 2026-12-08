<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [BP02B - Manage vocabularies](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/blob/main/bp02-configuration-governance-authority/bp02b-manage-vocabularies.md?ref_type=heads) / Dynamic view
</div>

# BP02B Dynamic View

## Source

> **See also: [BP02B - Manage vocabularies](business-process.md)** — business process overview, including actors, prerequisites, outcomes, and process steps.

---

## Trace

The process describes how the schema manager admin of the governance authority can manage vocabularies. It describe the main operation on how to create or update an vocabulary, with sending of notification and the dpecation of vocabularies.

![ACV Dynamic - BP02B Manage Vocabularies.png](media/ACV%20Dynamic%20-%20BP02B%20Manage%20Vocabularies.png)

1. **Create Vocabulary:** The schema manager admin creates a new vocabulary (e.g., using RDF Schema or OWL). The new vocabulary is developed according to defined syntactic and structural rules, including metadata, which ensure consistency, compatibility, and proper validation across schemas.
2. **Create new vocabulary version:** The schema manager admin selects an existing vocabulary and creates a new version to incorporate changes, enhancements, or stakeholder input.
3. **Validate vocabulary:** The vocabulary is verified through both syntax and semantic validation.While syntax validation is fully automated, semantic validation is performed through a combination of automated checks and manual review.
4. **Send validation notification:** Simpl-Open sends a report to the Governance Authority highlighting any validation issues detected in the vocabulary.
5. **Publish Vocabulary:** Once successfully validated, the new or updated vocabulary is published, and the previous version is immediately marked as deprecated.
6. **Deprecate Vocabulary Version:** A vocabulary version is deprecated when it is no longer aligned with current business needs, has been replaced by an updated version, or is no longer applicable for future use. Deprecation can occur in two scenarios:
   1. Version Update: When a new or updated version of a vocabulary is published, the previous version is automatically deprecated. While deprecated, it remains accessible to support legacy schemas, ensuring system continuity and backward compatibility. Access to deprecated versions is maintained either indefinitely or according to a defined sunset policy, depending on governance decisions.
   2. Full Vocabulary Deprecation: In cases where the entire vocabulary is deemed obsolete or irrelevant to ongoing business processes, all versions of that vocabulary are deprecated. This means it is no longer recommended for use in any context, and future schema development should not reference it.

---

## Participants

- _Governance Authority_