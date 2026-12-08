<!--
key: SIMPL-1748
type: L2 Requirement
summary: End user authentication process - api
status: Defined
priority: Low
impact_on: Requirements
published: "Yes"
requirement_type: [Functional]
requirement_priority: Must
components: [IAA]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-1274]
created: 2024-07-03
updated: 2026-12-01
-->

# SIMPL-1748 - End user authentication process - api

> **Trace:** [BP03B · SIMPL-10766](../../README.md) (L0) › [SIMPL-1274](../README.md) (L1) › SIMPL-1748 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Requirement priority: **Must** · Impact on: **Requirements**

<!-- field: description -->
## Description

Simpl shall provide an API that:

- shall check the identity of a data space participant end user.
- shall authenticate a data space participant end user verifying their identity.
- a third-party application can identify itself using client credentials, such as clientID and secret exchange, to impersonate a data space participant end user.
- shall provide to every authenticated third-party application identity their assigned roles and permissions.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1274 - Access control - end users to agent](../README.md) (L1 Requirement)

