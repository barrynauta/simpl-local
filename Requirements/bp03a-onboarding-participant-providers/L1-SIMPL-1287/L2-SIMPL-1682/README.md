<!--
key: SIMPL-1682
type: L2 Requirement
summary: Create credential request
status: In Progress
priority: Low
impact_on: Requirements
published: "Yes"
requirement_type: [Functional]
requirement_priority: Must
in_scope: "Y"
components: [Onboarding, IAA]
parents: [SIMPL-1287]
children: [SIMPL-2234, SIMPL-2235, SIMPL-2236, SIMPL-2237, SIMPL-2238, SIMPL-2239, SIMPL-32450]
created: 2024-07-03
updated: 2026-12-01
-->

# SIMPL-1682 - Create credential request

> **Trace:** [BP03A · SIMPL-10765](../../README.md) (L0) › [SIMPL-1287](../README.md) (L1) › SIMPL-1682 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · In Scope: **Y** · Requirement priority: **Must** · Impact on: **Requirements**

<!-- field: description -->
## Description

Simpl shall provide a UI and an API where:

- the approved applicant participant can create a private/public keypair and store them.
- the approved applicant participant can create and fill the request for credentials, including the public key and the needed information (e.g. OU, City, CN, FQDN ...).
- the approved applicant participant can submit the request for credentials to the data space Governance Authority and start the credentials creation process.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1287 - Onboarding of a new data space participant - finalizing onboarding](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-2234 - Approved applicant participant - create private/public keypair - UI](Epic-SIMPL-2234/README.md) (Epic)
- 🔗 [SIMPL-2235 - Approved applicant participant - store already created private/public keypair - UI](Epic-SIMPL-2235/README.md) (Epic)
- 🔗 [SIMPL-2236 - Approved applicant participant - create private/public keypair - API](Epic-SIMPL-2236/README.md) (Epic)
- 🔗 [SIMPL-2237 - Approved applicant participant - store already created private/public keypair - API](Epic-SIMPL-2237/README.md) (Epic)
- 🔗 [SIMPL-2238 - Approved applicant participant - create credentials creation request - UI](Epic-SIMPL-2238/README.md) (Epic)
- 🔗 [SIMPL-2239 - Approved applicant participant - create credentials creation request - API](Epic-SIMPL-2239/README.md) (Epic)
- 🔗 [SIMPL-32450 - Approved participant applicant submits credentials creation request](Epic-SIMPL-32450/README.md) (Epic)

