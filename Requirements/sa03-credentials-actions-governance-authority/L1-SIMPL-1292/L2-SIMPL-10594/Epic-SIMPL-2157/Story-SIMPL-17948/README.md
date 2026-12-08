<!--
key: SIMPL-17948
type: Story
summary: "[UI][REFACTOR] Participant views keypair details from the list"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-09-08
updated: 2026-12-01
-->

# SIMPL-17948 - [UI][REFACTOR] Participant views keypair details from the list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-17948 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story refactors the API endpoint used by the page to determine the currently installed credential, using the v2 endpoint.*

**As a**

user with the Tier 2 setup administration (ONBOARDER_M) role, on the participant agent settings page with an active credential (onboarding completed)

**I want to**

via a UI, be able to navigate from the list of keypairs to the detailed view of a keypair

**So that**

I can inspect the keypair's information and the credentials associated with it

**Acceptance Criteria:**

1. **GIVEN** I am logged in with the ONBOARDER_M role\
    **WHEN** I am viewing the keypair list on the participant agent settings page\
    **AND** the page needs to display which credential is currently active on the agent\
    **WHEN** I view the Credentials section\
    **THEN** the page invokes GET /tier1/v2/credentials/active to retrieve the currently active credential\
    **AND** if the returned credential matches one of the credentials bound to the opened keypair, that row is clearly marked with a visual indicator “Active”\
    **AND** if there is no match, no row is marked as Active
2. **GIVEN** I am viewing a keypair in the list\
    **WHEN** the keypair has no active credential bound\
    **THEN** no row in the credentials table is marked as Active
3. **GIVEN** I am logged in with the ONBOARDER_M role\
    **AND** I install a new credential via the Install Credentials action\
    **WHEN** the installation completes successfully\
    **THEN** the UI updates so the Active indicator moves from the previously active credential row (if any) to the newly installed credential row
4. **GIVEN** I am logged in with the ONBOARDER_M role\
    **AND** I attempt to install a new credential\
    **WHEN** the installation fails\
    **THEN** the Active indicator remains on the previously active credential row\
    **AND** no new row is marked as Active

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

