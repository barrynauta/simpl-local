<!--
key: SIMPL-28985
type: Story
summary: Route Security Events to the Security Logs Index
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-21587]
created: 2026-06-19
updated: 2026-12-01
-->

# SIMPL-28985 - Route Security Events to the Security Logs Index

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2940](../../../README.md) (L1) › [SIMPL-2970](../../README.md) (L2) › [SIMPL-21587](../README.md) (Epic) › SIMPL-28985 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*As* a Simpl-Open Operator,

*I want* security events to be routed to the dedicated security logs index,

*So that* they can be analysed separately from regular technical logs.

+**h3. *Acceptance Criteria***+

***AC1.1 - Security event identification***

*Given* logs are processed by the ingestion pipeline

*When* a log event matches a configured security event detection rule

*Then* the event is identified as a security event.

*Note: HTTP 401 and 403 authentication failures are used as the initial implementation example to validate the functionality. Additional security event detection rules may be configured in the future.*

***AC1.2 - Security event routing***

*Given* a log event is identified as a security event

*When* the event is processed by the ingestion pipeline

*Then* it is routed to the `security-logs*` index

*And* it is available for querying after the ingestion pipeline has completed processing.

***AC1.3 - Technical log routing remains unchanged***

*Given* a log event is not identified as a security event

*When* the event is processed

*Then* it continues to be routed to the existing technical logs destination.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-21587 - A Participant logs security events](../README.md) (Epic)

