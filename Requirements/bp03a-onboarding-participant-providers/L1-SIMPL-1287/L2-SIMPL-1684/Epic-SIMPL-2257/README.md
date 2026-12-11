<!--
key: SIMPL-2257
type: Epic
summary: The onboarded participant stores its credentials in its agent
status: Internal QA check
priority: Medium
epic_name: The onboarded participant stores its credentials in its agent
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-1684]
children: [SIMPL-268, SIMPL-269, SIMPL-282, SIMPL-2837, SIMPL-4042, SIMPL-5594, SIMPL-5595, SIMPL-13973, SIMPL-14459, SIMPL-14685, SIMPL-15669, SIMPL-17750, SIMPL-17945, SIMPL-22408]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2257 - The onboarded participant stores its credentials in its agent

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1287](../../README.md) (L1) › [SIMPL-1684](../README.md) (L2) › SIMPL-2257 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The onboarded participant stores its credentials in its agent**

<!-- field: description -->
## Description

**As an**

onboarded participant after a successful credential creation,

**I want to**

be able to retrieve and store the credentials in my agent,

**so that**

my agent's components will be able to use the credentials.

**Acceptance Criteria**

- **Given that I am an onboarded participant and my credential creation was successful, when I retrieve the credentials from the Dataspace Governance Authority (DGA), then I can securely store them in my agent for future use.**
- **Given that I am an onboarded participant agent, when I retrieve my Keycloak public key, then I can communicate it to the DGA for authentication purposes.**
- **Given that I am an onboarded participant user, when I initialize the local attribute copy, then my agent's components can reference and use these attributes in authorization processes.**
- **Given that I am an onboarded participant user with Tier 2 credentials, when I install the credentials into my agent, then my agent components can use them for authentication and secure communication.**
- **Given that I am an applicant participant with a "rejected" onboarding request, when I attempt to download my credentials archive, then I am able to retrieve the credentials for future reference or troubleshooting.**
- **Given that I am an applicant participant with an "approved" onboarding request, when I download my credentials archive, then I receive the necessary credentials to install in my agent.**
- **Given that I am a dataspace participant with an existing credential, when I download the latest credential, then I can install it in my agent to ensure continued access.**
- **Given that I am an onboarded participant with stored credentials, when my credentials are persisted in the authentication provider, then my agent can use them to authenticate requests within the dataspace.**
- **Given that I am an onboarded participant uploading new credentials, when the credentials are successfully uploaded, then the Tier 2 Gateway automatically restarts to apply the changes.**
- **Given that the system is configured to use HashiCorp Vault, when credentials or keys are stored, then they are securely persisted in Vault for enhanced security and management.**
- **Given that my credentials have been updated, when the system processes the update, then my agent's public key is asynchronously refreshed and propagated.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1684 - Credential request - tracking by participant](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-268 - \[UI\] Applicant dataspace participant user with "approved" onboarding request download credentials archive](Story-SIMPL-268/README.md) (Story)
- 🔗 [SIMPL-269 - \[UI\] Applicant dataspace participant user with "rejected" onboarding request download credentials archive](Story-SIMPL-269/README.md) (Story)
- 🔗 [SIMPL-282 - \[UI\] Onboarded participant user installs the credentials (Tier2)](Story-SIMPL-282/README.md) (Story)
- 🔗 [SIMPL-2837 - \[UI\] Onboarded participant user initialize the local attribute copy](Story-SIMPL-2837/README.md) (Story)
- 🔗 [SIMPL-4042 - \[UI\] Onboarded participant agent communicates keycloak public key to Dataspace Governance Authority](Story-SIMPL-4042/README.md) (Story)
- 🔗 [SIMPL-5594 - \[UI\] Dataspace participant downloads credentials](Story-SIMPL-5594/README.md) (Story)
- 🔗 [SIMPL-5595 - \[UI\] Dataspace participant installs the newer credential](Story-SIMPL-5595/README.md) (Story)
- 🔗 [SIMPL-13973 - \[UI\] Participant setting up the agent for the first time - install credentials](Story-SIMPL-13973/README.md) (Story)
- 🔗 [SIMPL-14459 - \[API\] Participant agent communicates its Tier 1 public key to the Dataspace Governance Authority](Story-SIMPL-14459/README.md) (Story)
- 🔗 [SIMPL-14685 - \[API\]\[IMPROVEMENT\] Participant agent notifies the governance authority about the new credential before credential installation](Story-SIMPL-14685/README.md) (Story)
- 🔗 [SIMPL-15669 - \[UI\]\[IMPROVEMENT\] Participant agent verifies credential validity via OCSP before installation](Story-SIMPL-15669/README.md) (Story)
- 🔗 [SIMPL-17750 - \[UI\]\[IMPROVEMENT\] Disable Download participant credential for APPLICANT once credential is installed](Story-SIMPL-17750/README.md) (Story)
- 🔗 [SIMPL-17945 - \[UI\]\[REFACTOR\] Dataspace participant downloads credentials](Story-SIMPL-17945/README.md) (Story)
- 🔗 [SIMPL-22408 - \[UI\]\[IMPROVEMENT\] Dataspace participant downloads credentials](Story-SIMPL-22408/README.md) (Story)

