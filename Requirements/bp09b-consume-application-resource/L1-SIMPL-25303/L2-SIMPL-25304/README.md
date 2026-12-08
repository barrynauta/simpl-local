<!--
key: SIMPL-25304
type: L2 Requirement
summary: A Consumer integrates parameters and secrets in the application deployment instructions
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-25303]
children: [SIMPL-24070]
created: 2026-03-20
updated: 2026-12-01
-->

# SIMPL-25304 - A Consumer integrates parameters and secrets in the application deployment instructions

> **Trace:** [BP09B · SIMPL-10773](../../README.md) (L0) › [SIMPL-25303](../README.md) (L1) › SIMPL-25304 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl‑Open shall allow an Application Consumer to integrate the parameters, secrets and inventory items required for the application deployment by mapping placeholder variables defined in the deployment template and, when applicable, by adding additional parameters that are relevant for the deployment but not included in the template. This include:

- Setting the placeholder variables that were not set by the Application Provider during the preparation;
- Adding sensitive credentials;
- Customising runtime parameters (inventory)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25303 - A Consumer finalises the preparation of the application deployment instructions](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-24070 - A consumer finalise the application deployment configuration](Epic-SIMPL-24070/README.md) (Epic)

