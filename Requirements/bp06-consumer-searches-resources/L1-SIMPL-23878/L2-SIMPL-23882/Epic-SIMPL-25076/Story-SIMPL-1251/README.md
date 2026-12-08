<!--
key: SIMPL-1251
type: Story
summary: Enforce policy on search filtering
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-25076]
created: 2024-07-02
updated: 2026-12-01
-->

# SIMPL-1251 - Enforce policy on search filtering

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-23878](../../../README.md) (L1) › [SIMPL-23882](../../README.md) (L2) › [SIMPL-25076](../README.md) (Epic) › SIMPL-1251 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Status:** -Further infos need to be aligned with Aruba- -Needs further refinement and dependencies are blocking- -Aligned with Aruba and ready for dev. All infos are collected in SIMPL-3873 and will be further comleted by Pietro and Melanie- \*\*

**+Business Process+**: Consumer search resources on the data space

*\[image: image-2024-11-08-14-12-03-451.png\]*

***\[image: image-2024-11-13-16-44-45-053.png\]***

+**User Story**+

As data Consumer and provider agent user, I want use an API to read search results filtered according to my access policies, so that I can read only search results based on my access policy.

+**Technical Description**+

**\[\[REDACTED\]\]**

**\[REDACTED\]**

**The component where the logic needs to be implemented is the query mapper adapter.**

Extend the quick and advance search in the adapter with filtering according to access policies.

Access are defined within the Self Description via ODRL expression. \[REDACTED\]

These expressions are stored within the self descriptions. Based on the assigned access policy, the action (read, consume) determines, that search results must be returned based on the assigned security attribute.

Security attributes are assigned to a user's role and can be determined from the Tier2 authentication token.

**Token Example must be provided by Aruba.** If the security attribute from the token matches the security attribute from the SD, the result can be returned based on the action of the SD. if none of the access policies of the SD has a security attribute that matches the user's security attributes, no results will be returned.

For this we need to parse the json web token (Aruba will provide a description on claim attribute) to extract the assigned security attributes of the requester and add a filtering using the attributes to the cypher query. The query extracts the attribute and queries the policy part of the self description.

- Parse JWT to extract payload to get the attributes of the caller
- inject attribute in cypher query to filter the results (Dummy Query Example (non cyper): SELECT \* FROM SD WHERE (access_policy.action = 'read' and assignee = $attribute) or (access_policy.action = 'use' and assignee = $attribute), also considering the time constraints if applicable.

More infos about the json web \[REDACTED\]

**AC:**

- filtering for access policy should be applied for quick and advance search
- the search results should be returned based on the filter criteria
- for the filtering security attributes from the consumer's JWT Token and access policy from the SD must be used

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25076 - The Governance Authority provides resource descriptions matching a quick search request from own catalogues](../README.md) (Epic)

