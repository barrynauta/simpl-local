<!--
key: SIMPL-12869
type: Story
summary: "[UI] Participant accessing the keypairs and credentials settings page"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-05-02
updated: 2026-12-01
-->

# SIMPL-12869 - [UI] Participant accessing the keypairs and credentials settings page

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-12869 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the *Tier 2 setup administration (ONBOARDER_M)* role, on the participant agent settings page with an active credential (onboarding completed)

**I want**

to view a list of all keypairs stored in the agent

**So that**

I can manage the agent's keypairs

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the ONBOARDER_M role\
    **WHEN** I access the participant agent settings page\
    **THEN** I can see a table listing all available keypairs retrieved from the agent\
    **AND** each row contains the following details:
    1. the human-readable name of the keypair
    2. whether it is the active keypair (i.e., bound to the currently installed credentials)
    3. the keypair creation date
    4. an "Export CSR" button
2. **GIVEN** that I am an unauthenticated user \
    **WHEN** I access the participant agent settings page\
    **THEN** I am shown a 401 Unauthorized landing page\*\*
3. **GIVEN** that I am a user without the ONBOARDER_M role\
    **WHEN** I access the participant agent settings page\
    **THEN** I am shown a 403 Forbidden landing page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

