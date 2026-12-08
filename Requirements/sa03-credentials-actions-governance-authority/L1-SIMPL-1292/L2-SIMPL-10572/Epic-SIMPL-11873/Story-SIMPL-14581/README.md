<!--
key: SIMPL-14581
type: Story
summary: "[UI] Dataspace Governance Authority views participant credential renewal request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14581 - [UI] Dataspace Governance Authority views participant credential renewal request

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14581 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 identity attributes manager (IATTR_M) role, navigating in the "Credentials" section on the Participant Detail Page in the Dataspace Governance Authority agent

**I want to**

see an indicator showing whether the selected participant has requested a credential renewal

**So that**

I can be informed about pending renewal activity and take necessary actions

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I access the participant detail page\
    **THEN** I see an indicator placed above the credentials table\
    **AND** the indicator displays whether the participant has requested a credential renewal
2. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that the participant has requested a credential renewal\
    **WHEN** I view the credential renewal indicator\
    **THEN** it shows a visible status message *"Credential renewal request Organisation \<Organization Name> requested a new set of credentials on \<renewal submission date>. You can issue a new set of credentials using the "Renew credentials" button in the overview section"*\
    **AND** the message contains the timestamp of when the renewal was submitted
3. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the participant has requested a credential renewal\
    **WHEN** I renew the credential by clicking the "Renew Credentials" button\
    **THEN** the credential is renewed\
    **AND** the renewal indicator disappears
4. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the participant has not requested a credential renewal\
    **WHEN** I view the credentials section\
    **THEN** no indicator for renewal request is shown above the table

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

