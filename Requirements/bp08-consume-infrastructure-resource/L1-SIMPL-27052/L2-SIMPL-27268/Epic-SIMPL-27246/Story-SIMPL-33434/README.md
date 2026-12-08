<!--
key: SIMPL-33434
type: Story
summary: Triggering DBaaS provisioning with notification
status: PBI Defined
priority: High
components: [Infrastructure Management]
release: [Major Release Q4-2026]
affected_release: [Major Release Q4-2026]
parents: [SIMPL-27246]
created: 2026-09-16
updated: 2026-12-03
-->

# SIMPL-33434 - Triggering DBaaS provisioning with notification

> **Trace:** [BP08 · SIMPL-10771](../../../../README.md) (L0) › [SIMPL-27052](../../../README.md) (L1) › [SIMPL-27268](../../README.md) (L2) › [SIMPL-27246](../README.md) (Epic) › SIMPL-33434 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

As an Infrastructure Provider,

I want to ensure that when the triggering mechanism is activated for a Database-as-a-Service (DBaaS) offer, the infrastructure deployment script manager provisions the DBaaS instance and dispatches the template-based email notification,

so that the email receiver can seamlessly retrieve their database connection details and access the operational DBaaS environment without manual intervention.

**Acceptance Criteria – Positive Scenarios**

**AC1 – Trigger Activation & Automated DBaaS Provisioning**

- Given the triggering mechanism is activated for a DBaaS infrastructure offer
- When the infrastructure deployment script manager activates the provisioning mechanism
- Then the SIMPL-Open infrastructure deployment script manager orchestrator automatically executes the assigned cloud-native DBaaS Deployment Script
- And provisions the target database instance, updating the status to Activated.

**AC2 – Automated Output Template Binding & Email Dispatch**

- Given the DBaaS instance provisioning has completed successfully
- When the execution pipeline resolves the required database connection outputs (e.g., host endpoint, port, database name)
- Then the SIMPL-Open script manager binds these parameters to the assigned localized DBaaS Output Template
- And automatically dispatches the completion email containing the populated connection metadata and a dynamic, secure credential link to the end user.

**AC3 – End-User DBaaS Access**

- Given the end user receives the automated DBaaS provisioning notification email
- When the user clicks the secure credential URL
- And the user authenticates and has both CP_CONSUMER and SIMPL_USER roles
- Then the Consumer Agent application directs the user straight to the single-resource credential page
- And displays the DBaaS connection parameters and masked database credentials, allowing full access to the provisioned database environment.

###### **Acceptance Criteria – Negative Scenarios****AC4 – DBaaS Execution Failure Handling & Notification Suppression**

- Given the DBaaS provisioning trigger mechanism has been activated
- When the DBaaS deployment script provisioning encounters an error,
- Then the platform marks the transaction status as FAILED
- And suppresses the generation and dispatch of the success credential Output Template email
- And generates a failure notification email to the end user.

**AC5 – Invalid Token Access Prevention**

- Given the DBaaS provisioning process completed and dispatched the access email
- When an end user attempts to access the database credentials using an expired secret URL token
- Then the platform blocks access and routes to the dedicated error view
- And prevents the exposure of database connection strings or authentication passwords.

**AC6 – Unauthorised User Access Prevention**

- Given the end user receives the automated DBaaS provisioning notification email
- When the user clicks the secure non-expired credential URL
- And the user authenticates and it is without CP_CONSUMER and SIMPL_USER roles
- Then the platform denies access to the resource credentials
- And prevents the retrieval or exposure of the DBaaS authentication tokens
- And displays the appropriate unauthorised access error.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27246 - A Provider generates and sends an output message with access details to the Consumer for a pre-provisioned infrastructure resource](../README.md) (Epic)

