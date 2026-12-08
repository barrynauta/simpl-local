<!--
key: SIMPL-13211
type: Story
summary: "Restructuring of e-mail template for provisioning status' due to post-configuration information split"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-27271]
created: 2025-05-13
updated: 2026-12-01
-->

# SIMPL-13211 - Restructuring of e-mail template for provisioning status' due to post-configuration information split

> **Trace:** [BP08 · SIMPL-10771](../../../../README.md) (L0) › [SIMPL-27052](../../../README.md) (L1) › [SIMPL-27268](../../README.md) (L2) › [SIMPL-27271](../README.md) (Epic) › SIMPL-13211 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Why**:

As a post-configuration script can now be uploaded separately from the deployment script (\[REDACTED\]), varied levels of detail in e-mails are required to accurately describe the provisioned resource.

**What:**

As an Infrastructure Provider,

I want to use appropriately detailed e-mail templates to notify the user of infrastructure resource state changes (provisioned, decommissioned, etc.)

So that the consumer has a very clear understanding of the resources state

**Acceptance Criteria**:

Given an Infrastructure Resource is requested to change state (provisioned or decommissioned)

When the resources' state change takes place

Then differing template selection is managed based on the contents of the cloud-init file, for delivering the appropriate detail in the e-mails sent to the Infrastructure Consumer

**Technical Info**:

We can no longer identify which type of resource is being provisioned based on the deployment script, so we will have to examine the contents of the cloud-init file to make the correct choice of email template

**Additional Notes**:

The development implementation and technical details are outlined further in \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27271 - A Provider generates and sends an output message with access details to the Consumer](../README.md) (Epic)

