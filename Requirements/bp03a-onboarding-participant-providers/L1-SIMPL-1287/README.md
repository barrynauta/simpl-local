<!--
key: SIMPL-1287
type: L1 Requirement
summary: Onboarding of a new data space participant - finalizing onboarding
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
requirement_priority: Must
release: [Major Release 1.0 Q4-2024-MVP, Minor Release Q3-2024]
parents: [SIMPL-10765]
children: [SIMPL-1682, SIMPL-1683, SIMPL-1684, SIMPL-1685, SIMPL-1686, SIMPL-1687, SIMPL-1688]
created: 2024-07-02
updated: 2026-12-01
-->

# SIMPL-1287 - Onboarding of a new data space participant - finalizing onboarding

> **Trace:** [BP03A · SIMPL-10765](../README.md) (L0) › SIMPL-1287 (L1)
>
> **L1 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Requirement priority: **Must**

<!-- field: description -->
## Description

Simpl shall provide support for the following:

- Creation of the public/private key pair by the applicant.
- Forwarding of the public key to the governance authority.
- Creation of the identity certificate by the governance authority: this certificate shall be stored with the relevant information about the new participant. In particular, the identity attributes selected during previous steps of the onboarding process shall be assigned to the new participant.
- Retrieving (by the applicant) the credentials newly created by the governance authority.
- Installation by the applicant of the credentials newly created by and retrieved from the governance authority.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10765 - BP03A – Onboarding of a New Dataspace Participant - Providers (data - application - infrastructure) & Consumers](../README.md) (L0 Requirement)

**Children**

- 🔗 [SIMPL-1682 - Create credential request](L2-SIMPL-1682/README.md) (L2 Requirement)
- 🔗 [SIMPL-1683 - Credential creation](L2-SIMPL-1683/README.md) (L2 Requirement)
- 🔗 [SIMPL-1684 - Credential request - tracking by participant](L2-SIMPL-1684/README.md) (L2 Requirement)
- 🔗 [SIMPL-1685 - Credential request - notification of completion](L2-SIMPL-1685/README.md) (L2 Requirement)
- 🔗 [SIMPL-1686 - Credentials installation and review - services](L2-SIMPL-1686/README.md) (L2 Requirement)
- 🔗 [SIMPL-1687 - Credentials installation and review - status and information](L2-SIMPL-1687/README.md) (L2 Requirement)
- 🔗 [SIMPL-1688 - Credentials installation and review - identity attributes check](L2-SIMPL-1688/README.md) (L2 Requirement)

