<!--
key: SIMPL-28986
type: Story
summary: Create Security Logs Dashboard in Kibana
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Observability]
parents: [SIMPL-10742]
created: 2026-06-19
updated: 2026-12-01
-->

# SIMPL-28986 - Create Security Logs Dashboard in Kibana

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2918](../../../README.md) (L1) › [SIMPL-2916](../../README.md) (L2) › [SIMPL-10742](../README.md) (Epic) › SIMPL-28986 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Why**

Security Analysts need a dedicated dashboard that provides a clear overview of security events and supports the investigation of authentication and authorization failures.

**What**

As a Simpl-Open Security Analyst,

I want to view security events in a dedicated dashboard,

so that I can monitor their occurrence over time and investigate individual events.

**Acceptance Criteria**

##### **AC1: Security event overview**

Given security events are available

When a Security Analyst opens the Security Events dashboard

Then the dashboard displays:

- An Amount of Security Events line chart showing the number of events over time
- A Security Events table listing individual security events
- The events ordered from newest to oldest

##### **AC2: Filtering**

Given the Security Events dashboard is open

When a Security Analyst applies a time-range filter or search query

Then both the Amount of Security Events chart and the Security Events table display only events matching the selected filters.

##### **AC3: Updated event data**

Given a new security event has been processed by the monitoring platform

When a Security Analyst refreshes the dashboard

Then the event is displayed if it matches the active filters.

##### **AC4: Authorized access**

Given a user has the Security Analyst or Administrator role

When the user accesses the monitoring platform

Then the Security Events dashboard is visible and accessible

And the security event data is displayed.

##### **AC5: Unauthorized access**

Given a user does not have the Security Analyst or Administrator role

When the user accesses the monitoring platform

Then the Security Events dashboard and its dedicated area are not listed

And direct access through a dashboard URL is denied

And an authorization error is displayed

And no security event data is disclosed.

##### **AC6: Authentication and authorization events**

Given security event processing is operational

When a monitored application produces an HTTP 401 or 403 response

Then a corresponding security event is stored by the monitoring platform

And the event becomes visible in the Security Events dashboard after processing is completed.

#### **Technical details**

- The dashboard is implemented as a Kibana dashboard in the Kibana space with ID security.
- The exported dashboard and all dependent saved objects are stored as an NDJSON file in the monitoring repository.
- The NDJSON file is version-controlled and delivered as part of the monitoring stack.
- The existing dashboard-loading mechanism imports the file automatically during deployment.
- The dashboard uses the security-logs Kibana data view, backed by the security-logs data stream.
- Access is mapped from the security_analyst and administrator Keycloak roles to the corresponding monitoring-platform permissions.
- Access restriction can be verified using a user without either required role and attempting both normal navigation and direct URL access.
- Dashboard data can be verified by sending a test request that produces an HTTP 401 or 403 response through a monitored application endpoint.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10742 - A Participant uses pre-configured dashboards for monitoring](../README.md) (Epic)

