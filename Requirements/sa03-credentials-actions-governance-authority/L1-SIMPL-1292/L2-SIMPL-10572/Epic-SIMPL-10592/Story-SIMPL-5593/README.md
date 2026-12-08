<!--
key: SIMPL-5593
type: Story
summary: "[UI] Dataspace Governance Authority - participant detail page - renew the participant credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-10592]
created: 2024-10-02
updated: 2026-12-01
-->

# SIMPL-5593 - [UI] Dataspace Governance Authority - participant detail page - renew the participant credentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-5593 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager (IATTR_M)* role in the Dataspace Governance Authority, in the Participants Management page, viewing the participant detail information page

**I want to**

renew the participant's credentials

**So that**

the participant agent can continue to operate in the data space

**Acceptance Criteria**

1. **Given that the user is logged in with the IATTR_M \_\_ role and viewing the Participant detail information page, then a "Renew Credentials" button is visible, allowing the user to initiate the credential renewal process.**
2. **Given that the user is logged in with the IATTR_M role and the participant has previously created credentials (i.e., the Certificate Signing Request has been submitted), then the "Renew Credentials" button is enabled for the user to click.**
3. **Given that the user is logged in with the IATTR_M role but the participant has not created any credentials (i.e., no Certificate Signing Request was submitted), then the "Renew Credentials" button is disabled, indicating that renewal is not possible.**
4. **Given that the user is logged in with the IATTR_M role and the "Renew Credentials" button is enabled, when the user clicks the "Renew Credentials" button, then the system sends a POST request to the /credential/renew API endpoint with the required participant identifier, and upon successful renewal, a success message is displayed on the UI and the credentials are updated in the system, showing that the operation was completed.**
5. **Given that the user clicks the "Renew Credentials" button, then the UI shows a loading spinner or progress indicator while the system processes the credential renewal request. Once completed, the loading indicator disappears, showing either a success or failure message.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

