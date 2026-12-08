<!--
key: SIMPL-27807
type: L2 Requirement
summary: A Governance Authority maps the identity attributes for a resource description request received from a Trusted Governance Authority
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-4492]
children: [SIMPL-29217, SIMPL-30844]
created: 2026-05-19
updated: 2026-12-01
-->

# SIMPL-27807 - A Governance Authority maps the identity attributes for a resource description request received from a Trusted Governance Authority

> **Trace:** [BP06 · SIMPL-10769](../../README.md) (L0) › [SIMPL-4492](../README.md) (L1) › SIMPL-27807 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall support a Governance Authority receiving a request for details of a resource description from Trusted Governance Authority.

Furthermore, Simpl-Open shall support the Governance Authority to map the identity attributes based on the identity attribute mapping defined during the federation configuration, that it receives along with the request.

This will ensure correct authorisation and policy enforcement in the trustor data space.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-4492 - A Consumer consults the returned resources of a search request](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-29217 - A Governance Authority handles request for the details of a resource description from a Trusted Governance Authority via API](Epic-SIMPL-29217/README.md) (Epic)
- 🔗 [SIMPL-30844 - A Governance Authority maps identity attributes from a request for the details of a resource description](Epic-SIMPL-30844/README.md) (Epic)

