<!--
key: SIMPL-22688
type: L2 Requirement
summary: The Governance Authority notifies the Provider about the metadata quality
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-14687]
children: [SIMPL-24062]
created: 2026-01-02
updated: 2026-12-01
-->

# SIMPL-22688 - The Governance Authority notifies the Provider about the metadata quality

> **Trace:** [BP05B · SIMPL-10768](../../README.md) (L0) › [SIMPL-14687](../README.md) (L1) › SIMPL-22688 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall support the Governance Authority to automatically notify the metadata quality feedback to a Provider that submitted a resource description by:

- Informing them about the metadata quality overall score;
- Informing them about the metadata quality dimension score for each dimension;
- Informing them about the metadata quality classification for the metadata quality overall score;
- Informing them about the metadata quality classification for each dimension;
- Informing them whether the level of metadata quality was sufficient for publication based on the quality threshold.

The notification shall be triggered automatically after the metadata quality calculation is completed and shall not require a manual action by the Governance Authority.

The recipient of the notification shall be the Provider associated with the submitted resource description, as registered in the system.

Simpl-Open shall ensure reliable processing of the notification and shall log notification delivery failures.

Additionally, the Provider can at all times retrieve the metadata quality scores overall, for each dimension, and the individual metadata quality scores related to each dimension for their published resources.

Simpl-Open shall provide this retrieval capability via the UI and API without requiring a prior notification to be available.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14687 - The Governance Authority publishes a Resource description](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-24062 - The Governance Authority notifies the Provider about metadata quality results](Epic-SIMPL-24062/README.md) (Epic)

