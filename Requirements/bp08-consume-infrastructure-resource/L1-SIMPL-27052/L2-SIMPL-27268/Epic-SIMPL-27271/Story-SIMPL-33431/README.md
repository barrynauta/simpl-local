<!--
key: SIMPL-33431
type: Story
summary: Triggering K8S cluster provisioning with notification
status: PBI Defined
priority: High
components: [Infrastructure Management]
release: [Major Release Q4-2026]
affected_release: [Major Release Q4-2026]
parents: [SIMPL-27271]
created: 2026-09-16
updated: 2026-12-03
-->

# SIMPL-33431 - Triggering K8S cluster provisioning with notification

> **Trace:** [BP08 · SIMPL-10771](../../../../README.md) (L0) › [SIMPL-27052](../../../README.md) (L1) › [SIMPL-27268](../../README.md) (L2) › [SIMPL-27271](../README.md) (Epic) › SIMPL-33431 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As an** Infrastructure Provider,

**I want** to ensure that when the triggering mechanism is activated for a Kubernetes (K8S) offer, the infrastructure deployment script manager provisions the K8S and dispatches the template-based email notification,

**so that** the email receiver  can seamlessly retrieve their connection details and access the operational K8S environment without manual intervention.

**Acceptance Criteria – Positive Scenarios**

**AC1 – Trigger Activation & Automated K8S Provisioning**

- Given the triggering mechanism is activated for a K8S infrastructure offer
- When the infrastructure deployment script manager activates the provisioning mechanism
- Then the SIMPL-Open infrastructure deployment script manager orchestrator automatically executes the assigned cloud-native K8S Deployment Script
- And provisions the target K8S cluster instances, updating the status to Activated

**AC2 – Automated Output Template Binding & Email Dispatch**

- Given the K8S cluster provisioning has completed successfully
- When the execution pipeline resolves the required cluster access outputs
- Then the SIMPL-Open script manager binds these parameters to the assigned localized K8S Output Template
- And automatically dispatches the completion email containing the populated connection metadata and a dynamic, secure credential link to the end user.

**AC3 – End-User K8S Cluster Access**

- Given the end user receives the automated K8S provisioning notification email
- When the user clicks the secure credential URL
- And the user authenticates and has both CP_CONSUMER and SIMPL_USER roles
- Then the Consumer Agent application directs the user straight to the single-resource credential page
- And displays the K8S cluster token credentials, allowing full access to the provisioned K8S environment.

**Acceptance Criteria – Negative Scenarios**

**AC4 – K8S Execution Failure Handling & Notification Suppression**

- Given the K8S provisioning trigger mechanism has been activated
- When the K8S cluster deployment script provisioning encounters an error
- Then the platform marks the transaction status as FAILED
- And suppresses the generation and dispatch of the success credential Output Template email
- And generates a failure notification email to the end user.

**AC5 – Invalid Token Access Prevention**

- Given the K8S provisioning process completed and dispatched the access email
- When an end user attempts to access the cluster credentials using an expired URL token
- Then the platform blocks access and routes to the dedicated error view
- And prevents the exposure of cluster authentication tokens.

**AC6 – Unauthorised User Access Prevention**

- Given the end user receives the automated K8S provisioning notification email
- When the user clicks the secure non-expired credential URL
- And the user authenticates and it is without both CP_CONSUMER and SIMPL_USER roles
- Then the platform denies access to the resource credentials
- And prevents the retrieval or exposure of the K8S cluster authentication tokens
- And displays the appropriate unauthorised access error.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27271 - A Provider generates and sends an output message with access details to the Consumer](../README.md) (Epic)

