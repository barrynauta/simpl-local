<!--
key: SIMPL-28984
type: Story
summary: Create a dedicated security logs index
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-21587]
created: 2026-06-19
updated: 2026-12-01
-->

# SIMPL-28984 - Create a dedicated security logs index

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2940](../../../README.md) (L1) › [SIMPL-2970](../../README.md) (L2) › [SIMPL-21587](../README.md) (Epic) › SIMPL-28984 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*As* a Simpl-Open Operator,

*I want* security events to be stored in a dedicated security logs index,

*So that* security-related logs can be queried and managed independently from other technical logs.

**Acceptance Criteria**

***AC1.1 - Dedicated security logs index***

Given a business or technical log event containing an HTTP 401 or HTTP 403 response is processed by the ingestion pipeline

*When* the event is indexed

*Then* the event is stored in a dedicated `security-logs` index.

***AC1.2 - Index management***

*Given* the security-logs index exists

*When* the index and template configuration are inspected

*Then* an index template named security-template exists

*And* the template applies to the security-logs\* index pattern

*And* the template references the security-ilm ILM policy

*And* the template contains mappings for the security log fields, including @timestamp, message, namespace, http.status and ipAddress

*And* the security-logs index has the security-ilm policy attached.

***AC1.3 - Retention***

*Given* the ILM policy is applied

*When* the policy configuration is inspected

*Then* it contains a delete phase configured with the agreed security-log retention period.

**Technical Info:**

- Repository: \[https://code.europa.eu/simpl/simpl-open/development/monitoring/eck-monitoring\]
- Index template location: /charts/kibana/templates/security-template-log.json
- The default security-log retention period is configurable and is currently set to 365 days.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-21587 - A Participant logs security events](../README.md) (Epic)

