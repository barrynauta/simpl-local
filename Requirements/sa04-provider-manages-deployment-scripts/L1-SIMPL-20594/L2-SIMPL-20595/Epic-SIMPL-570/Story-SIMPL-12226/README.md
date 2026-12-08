<!--
key: SIMPL-12226
type: Story
summary: "Adding the second type of Deployment Script: Terraform"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Major Release Q2-2025]
parents: [SIMPL-570]
created: 2025-04-10
updated: 2026-12-01
-->

# SIMPL-12226 - Adding the second type of Deployment Script: Terraform

> **Trace:** [SA04 · SIMPL-20583](../../../../README.md) (L0) › [SIMPL-20594](../../../README.md) (L1) › [SIMPL-20595](../../README.md) (L2) › [SIMPL-570](../README.md) (Epic) › SIMPL-12226 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Why:**

SIMPL's Infrastructure Provisioner Module currently accepts Crossplane as the only type of deployment scripts. Since not all Infrastructure Providers support Crossplane, to extend the compatibility and flexibility of SIMPL's infrastructure provisioning module, Terraform scripts are also going to be accepted as an additional type of the deployment script while still supporting crossplane, too.

**What:**

*As an infrastructure provider*

*I want to be able to upload Terraform Deployment Scripts*

So that I can provisioning VM resources with Cloud Providers who support Terraform

It will therefore be possible to provision a Virtual Machine resource using either Crossplane or Terraform.

Terraform is detailed in the Confluence page for Automate Resource Provisioning using Terraform Providers.

\[REDACTED\]

**AC:**

**Scenario 1:**

Given I am an infrastructure provider user who is authenticated and authorised to manage deployment scripts

When I upload a valid Terraform deployment script

Then the script is validated and stored

**Scenario 2:**

Given I am an infrastructure provider user authenticated and authorised to manage deployment scripts

When I upload an invalid Terraform deployment script

Then the script is rejected and the user gets a message explaining the error

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-570 - A Provider uploads a new deployment script](../README.md) (Epic)

