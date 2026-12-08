<!--
key: SIMPL-24483
type: L2 Requirement
summary: "The Governance Authority persists audit data"
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
components: [Observability]
parents: [SIMPL-24477]
children: [SIMPL-24858]
created: 2026-02-26
updated: 2026-12-01
-->

# SIMPL-24483 - The Governance Authority persists audit data

> **Trace:** [BP12D · SIMPL-10779](../../README.md) (L0) › [SIMPL-24477](../README.md) (L1) › SIMPL-24483 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall support the Governance Authority to automatically persist the collected audit data provided by the Participants in the audit repository, which has following characteristics:

- The audit data are stored in a common standard file format (e.g. JSON) with a storage solution adapted to the specific type of audit data;
- The audit repository is append-only;
- Information about the origin and exchange of the audit data is captured e.g. Participant information, audit rule, timing.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24477 - The Governance Authority persists audit data from Participants](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-24858 - The Governance Authority persists the audit data](Epic-SIMPL-24858/README.md) (Epic)

