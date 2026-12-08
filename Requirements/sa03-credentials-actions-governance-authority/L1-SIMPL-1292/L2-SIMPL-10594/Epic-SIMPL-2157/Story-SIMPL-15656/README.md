<!--
key: SIMPL-15656
type: Story
summary: "[UI] Participant sorts credentials bound to a keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-07-15
updated: 2026-12-01
-->

# SIMPL-15656 - [UI] Participant sorts credentials bound to a keypair

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-15656 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 setup administration (ONBOARDER_M) role, on the keypair detail view in the participant agent settings page

**I want to**

sort the list of credentials bound to the selected keypair by issuance date, status, or expiration date

**So that**

I can quickly locate credentials based on recency, lifecycle state, or expiry timing

**Acceptance Criteria:**

1. **GIVEN** that I am a user logged in with the ONBOARDER_M role\
    **WHEN** I access the keypair detail page\
    **THEN** I should see the credentials table with sortable column headers for "Issuance date", "Status", and "Expiration date"
2. **GIVEN** that I have selected "Issuance date" as the sort criterion\
    **WHEN** I choose the ascending direction\
    **THEN** the credential list should be sorted chronologically by issuance date from oldest to newest
3. **GIVEN** that I have selected "Issuance date" as the sort criterion\
    **WHEN** I choose the descending direction\
    **THEN** the credential list should be sorted in reverse chronological order from newest to oldest
4. **GIVEN** that I have selected "Status" as the sort criterion\
    **WHEN** I choose the ascending direction\
    **THEN** the credential list should be sorted alphabetically by status (e.g., from "Expired" to "Valid")
5. **GIVEN** that I have selected "Status" as the sort criterion\
    **WHEN** I choose the descending direction\
    **THEN** the credential list should be sorted alphabetically in reverse order by status
6. **GIVEN** that I have selected "Expiration date" as the sort criterion\
    **WHEN** I choose the ascending direction\
    **THEN** the credential list should be sorted chronologically by expiration date from earliest to latest
7. **GIVEN** that I have selected "Expiration date" as the sort criterion\
    **WHEN** I choose the descending direction\
    **THEN** the credential list should be sorted by expiration date from latest to earliest
8. **GIVEN** that I have sorted the credential list by any of the supported criteria\
    **WHEN** I navigate through paginated results\
    **THEN** the selected sort order should remain consistently applied across all pages

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

