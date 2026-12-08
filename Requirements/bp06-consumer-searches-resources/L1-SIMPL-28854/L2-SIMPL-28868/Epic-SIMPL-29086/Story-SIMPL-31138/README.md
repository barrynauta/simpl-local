<!--
key: SIMPL-31138
type: Story
summary: "[API-Implementation] A Governance Authority provides resource descriptions matching a quick search request from a Trusted Governance Authority"
status: PBI INTERNAL QA
priority: High
components: [Search]
parents: [SIMPL-29086]
created: 2026-08-04
updated: 2026-12-03
-->

# SIMPL-31138 - [API-Implementation] A Governance Authority provides resource descriptions matching a quick search request from a Trusted Governance Authority

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-28854](../../../README.md) (L1) › [SIMPL-28868](../../README.md) (L2) › [SIMPL-29086](../README.md) (Epic) › SIMPL-31138 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** provide resource descriptions for a quick search request, belonging to the selected federated catalogues of my data space, matching the submitted search terms and complies with the discovery access policies

**so that** the resource description can be provided to the Trusted Governance Authority.

**Acceptance criteria**

#### AC1 - Trusted GA requests quick search result from trustor

**Given** I am a Trustor Governance Authority

**When** I receive a quick search request from a Trusted Governance Authority

**And** the Consumer's identity attributes are mapped according to the federation-defined attribute mappings

**Then** a list of resource descriptions is returned

**And** the returned list only includes resource descriptions belonging to the catalogues specified in the search query

**And** the returned list only includes resource descriptions for which at least one of the properties match the search terms

**And** the returned list only includes resource descriptions whose discovery access policies are satisfied considering the mapped identity attributes

#### AC2 - Non trusted GA request quick search result from trustor

**Given** I am a Trustor GA

**When** I receive a quick search request from someone who is not a Trusted GA

**Then** I reject the request with error code 403

#### AC3 - Trusted GA request quick search result from trustor with invalid search string

**Given** I am a Trustor GA

**When** I receive a quick search request from a Trusted GA with an invalid search query

**Then** I reject the request with error code 400

#### AC4 - Return empty result if no matching search results can be found

**Given** I am a Trustor GA

**When** the valid and authorized search request does not find any matching search results

**Then** the Trusted GA receives an empty list.

##### Flow:

*\[image: quickSearch.png\]*

##### Technical Design

- implement API Simpl-31880 /selfDescriptions
- map the passed identity attributes at trustor side and validate policies (default: user attributes are passed as header filled from IAA gateway, but if they are in addition passed as parameters for the special case the trusted governance authority is acting in the name of the consumer, then they have to be used instead of the user attributes from the header. see steps 5 - 11 using this [IAA interface](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/v2.15.0/simpl-api-iaa/src/main/resources/static/openapi/tier-1/securityattributesprovider-tier1-v2.yaml?ref_type=tags)\
  *\[image: AttributeMappingSequence.png\]*
- look up in the resultset of mapping where these passed identity attributes matches the code of remoteAuthorityAttribute and replace them with the code of localAuthorityAttribute.\
  In addition add Code of any additionalIdentityAttributes to the result of mapped user attributes.
- perform quick query with passed mapped identity attributes as parameter against catalogue
- handle error codes
- implement Test cases

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29086 - A Governance Authority provides resource descriptions matching a quick search request from a Trusted Governance Authority](../README.md) (Epic)

