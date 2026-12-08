<!--
key: SIMPL-28983
type: Story
summary: Provision Security Logging Resources with Helm Chart
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-21587]
created: 2026-06-19
updated: 2026-12-01
-->

# SIMPL-28983 - Provision Security Logging Resources with Helm Chart

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2940](../../../README.md) (L1) › [SIMPL-2970](../../README.md) (L2) › [SIMPL-21587](../README.md) (Epic) › SIMPL-28983 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*As* a Platform Administrator,

*I want* to provision security logging resources through the monitoring Helm chart,

*So that* all required Elasticsearch resources are created automatically and consistently during deployment.

+**h3. *Acceptance Criteria***+

***AC1.1 - Security logging resources provisioning***

*Given* the monitoring Helm chart is deployed

*When* the deployment is executed

*Then* the following Elasticsearch resources exist and can be inspected in Elasticsearch:

- security logs role
- security logs user
- security logs index template
- security logs ILM policy

*And* their effective configuration can be verified through the applicable Elasticsearch APIs

*And* the role and user are not required to appear in Kibana’s role and user management UI when provisioned through `roles.yml` and the file realm

*And* each resource matches the configuration defined by the monitoring Helm chart.

***AC1.2 - Automated deployment***

*Given* the monitoring Helm chart contains the required security logging resources

*When* the monitoring stack is deployed

*Then* the Helm deployment completes successfully

*And* the required Elasticsearch resources are created without manual intervention.

***AC1.3 - Initial authentication setup***

*Given* security access is enabled

*When* the monitoring stack is deployed

*Then* the security role grants the configured privileges for the security logs index and Security Kibana space

*And* the configured security user is assigned that role

**Technical Notes**

Because the role and user are file-based, they are not expected to appear in Kibana, verify the role through Elasticsearch Security API:

```java
curl -k -u elastic:<password> \
  https://<elasticsearch-host>/_security/role/<security-role-name>
```

Verify the user and its assigned role by authenticating as the provisioned security user:

```java
curl -k -u <security-user>:<password> \ https://<elasticsearch-host>/_security/_authenticate
```

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-21587 - A Participant logs security events](../README.md) (Epic)

