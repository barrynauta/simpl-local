<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / BP03A — Onboarding of a new data space Participant (Providers & Consumers)
</div>

# BP03A – Onboarding of a new data space Participant — Providers (data – application – infrastructure) & Consumers

> **Requirements:** [BP03A requirements](README.md): the L0 item, its L1 requirements and the full tree.


## Canonical source
[https://simpl-programme.ec.europa.eu/book-page/3a-onboarding-new-dataspace-participant-providers-data-application-infrastructure](https://simpl-programme.ec.europa.eu/book-page/3a-onboarding-new-dataspace-participant-providers-data-application-infrastructure)

> **See also: [Dynamic view](bp03a-dynamic-view.md)** — sequence diagram showing how this business process executes at runtime, with links to each participating solution.

## Overview

This business process covers the onboarding process for a new _Applicant_. Both _Providers_ and _Consumers_ can apply to a data space and will be referred to as (data space) _Applicants_ from here on.

It includes the following main steps:

- **Prepare & submit onboarding request** — the _Applicant_ submits the onboarding request to the _Governance Authority_ for review.
- **Review onboarding request** — the _Governance Authority_ verifies the _Applicant_'s onboarding request against a predefined set of criteria and the alignment with the data space objectives.
- **Generate public/private keypair** — the _Applicant_ deploys and configures the Simpl-Open agent and uses the agent to generate a public/private key pair to enable encrypted communications and data integrity within the data space.
- **Create & sign security credentials** — the _Governance Authority_ creates and signs digital security credentials (e.g. x.509 certificates) that incorporate the _Applicant_'s public key. These credentials serve as proof of identity and are validated through the issuance of certifications by the _Governance Authority_.
- **Store & install security credentials** — the _Applicant_ stores and installs the signed identity security credentials in its Simpl-Open Agent.

## Actors

- _Governance Authority_
- _Applicant_

## Assumptions

- Data space _Applicants_ are assumed to be an organisation and not an individual person.
- The person/people acting on behalf of the _Applicant_, applying to the data space, are assumed to be a member of the _Applicant_ organisation's directory.
- **Data space specifications** — the document(s) describing the data space's objectives, candidature criteria and requirements applicable to an organisation for onboarding are developed and available to a potential _Applicant_ (e.g. website publication).

## Prerequisites

- **Data space is configured** — the _Governance Authority_ has defined the onboarding procedure, the active monetisation model(s), its associated Dunning policy and the identity attributes relevant for the data space (BP02).

![BP03A figure 1](media/bp03a-figure-1.png)
*BP03A figure 1 — overview*

![BP03A figure 2](media/bp03a-figure-2.png)
*BP03A figure 2 — detailed*

## Process steps

### Trigger — onboarding of a new data space Participant

The _Participant_ initiates the preparation and submission of the onboarding request.

### BP03A.01 Prepare & submit onboarding request

The _Applicant_ prepares a comprehensive application to participate in the data space by gathering the required information based on the documentation made available by the _Governance Authority_ (see prerequisite 1). After preparation, the _Applicant_ fills in the forms and provides any other documents that may be mandatory (following the rules defined by the _Governance Authority_) to the _Governance Authority_ for review.

### BP03A.02 Monetisation model agreement

The _Governance Authority_ presents the configured monetisation model applicable to the _Participant_ type of the _Applicant_, who shall agree to the monetisation model's terms and conditions, its associated Dunning policy, and the handling of their data by the _Governance Authority_ for billing purposes. In addition, the _Applicant_ may select monetisation model options, such as periodicity or tier, if applicable. The agreement of the _Applicant_, the associated applicable monetisation model details, and the selected options are stored and recorded. Once the _Applicant_ agrees to the monetisation model proposed, the _Governance Authority_ may trigger the monetisation lifecycle accordingly.

### BP03A.03 Review onboarding request

After receiving the onboarding request, the _Governance Authority_ starts the review process. It verifies the _Applicant_'s onboarding request against a predefined set of criteria and the alignment with the data space objectives (see prerequisite 1). The review can be either manual or automatic. As an outcome:

- The _Governance Authority_ can **approve** the onboarding request: the process continues at the start of the billing cycle in BP03A.04.
- The _Governance Authority_ can **reject** the onboarding request: the _Applicant_ is notified at BP03A.12.
- If **deficiencies** are found, the _Applicant_ has the possibility to address them and start over from BP03A.01.

### BP03A.04 Trigger monetisation lifecycle

The onboarding request triggers the start of BP14, which detects and triggers Payable Events (e.g. onboarding-related fee). The process continues to the identification of identity attributes in BP03A.05.

### BP03A.05 Identify identity attributes

As part of the approval process the _Governance Authority_ identifies the relevant identity attributes of the _Applicant_ that will be used for authentication.

### BP03A.06 Agent deployment

If the application is approved, the _Applicant_ downloads the minimal set of Simpl-Open modules required for an operative Simpl-Open. The _Applicant_ then deploys and configures the modules on its infrastructure to establish the necessary environment for participating within the data space.

### BP03A.07 Generate public/private keypair

The _Applicant_'s agent generates a public/private key pair to enable encrypted communications and data integrity within the data space. The private key is securely stored in the Simpl-Open agent. The _Applicant_ shares the public key with the _Governance Authority_ to request signed security credentials.

### BP03A.08 Create & sign security credentials

The _Governance Authority_ creates and signs digital security credentials (e.g. x.509 certificates) that incorporate the _Applicant_'s public key. These credentials serve as proof of identity and are validated through the issuance of certifications by the _Governance Authority_, ensuring they are securely linked to the correct entity.

### BP03A.09 Provide the security credentials

The _Governance Authority_ provides the signed security credentials to the _Applicant_. The security credentials are essential to ensure secure operations within the data space.

### BP03A.10 Store & install security credentials

The _Applicant_ stores and installs the signed identity security credentials in its Simpl-Open Agent.

### BP03A.11 Notification of successful onboarding

The _Applicant_ is notified that they are now fully onboarded to the data space and from now on are a _Participant_.

### BP03A.12 Notify onboarding request rejected

The _Applicant_ is notified that their onboarding request has been rejected.

## High-level requirements

| ID | Title | Local copy |
|----|-------|------------|
| 3A.1 | Registration of onboarding request — Simpl should allow the dataspace Governance Authority to define rules for the onboarding request. | [3a1-…](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/blob/main/bp03a-onboarding-participant-providers/bp3a1-onboarding-new-data-space-participant-registration-onboarding-request.md?ref_type=heads) |
| 3A.2 | Review of the onboarding request — Simpl shall provide support for the review of the onboarding requests. | [3a2-…](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/blob/main/bp03a-onboarding-participant-providers/bp3a2-onboarding-new-data-space-participant-review-onboarding-request.md?ref_type=heads) |
| 3A.3 | Attribute placement during onboarding — Simpl shall provide support to position identity attributes. | [3a3-…](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/blob/main/bp03a-onboarding-participant-providers/bp3a3-onboarding-new-data-space-participant-attribute-placement-during-onboarding.md?ref_type=heads) |
| 3A.4 | Finalizing onboarding — Simpl shall provide support for the following. | [3a4-…](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/blob/main/bp03a-onboarding-participant-providers/bp3a4-onboarding-new-data-space-participant-finalizing-onboarding.md?ref_type=heads) |
| 3A.5 | Applicant agrees to the applicable monetisation model. | [3a5-…](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/blob/main/bp03a-onboarding-participant-providers/bp3a5-applicant-agrees-applicable-monetisation-model.md?ref_type=heads) |
| 3A.6 | Governance Authority triggers the monetisation lifecycle. | [3a6-…](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/blob/main/bp03a-onboarding-participant-providers/bp3a6-governance-authority-triggers-monetisation-lifecycle.md?ref_type=heads) |

Detail pages for HLRs on the public site (note: source-site swaps 3A.3 ↔ 3A.4 slugs):

- 3A.1 → [https://simpl-programme.ec.europa.eu/book-page/3a1-onboarding-new-data-space-participant-registration-onboarding-request](https://simpl-programme.ec.europa.eu/book-page/3a1-onboarding-new-data-space-participant-registration-onboarding-request)
- 3A.2 → [https://simpl-programme.ec.europa.eu/book-page/3a2-onboarding-new-data-space-participant-review-onboarding-request](https://simpl-programme.ec.europa.eu/book-page/3a2-onboarding-new-data-space-participant-review-onboarding-request)
- 3A.3 → [https://simpl-programme.ec.europa.eu/book-page/3a4-onboarding-new-data-space-participant-attribute-placement-during-onboarding](https://simpl-programme.ec.europa.eu/book-page/3a4-onboarding-new-data-space-participant-attribute-placement-during-onboarding) *(URL has `3a4-` prefix but content is HLR 3A.3)*
- 3A.4 → [https://simpl-programme.ec.europa.eu/book-page/3a3-onboarding-new-data-space-participant-finalizing-onboarding](https://simpl-programme.ec.europa.eu/book-page/3a3-onboarding-new-data-space-participant-finalizing-onboarding) *(URL has `3a3-` prefix but content is HLR 3A.4)*
- 3A.5 → [https://simpl-programme.ec.europa.eu/book-page/3a5-applicant-agrees-applicable-monetisation-model](https://simpl-programme.ec.europa.eu/book-page/3a5-applicant-agrees-applicable-monetisation-model) (Issue ID SIMPL-6700)
- 3A.6 → [https://simpl-programme.ec.europa.eu/book-page/3a6-governance-authority-triggers-monetisation-lifecycle](https://simpl-programme.ec.europa.eu/book-page/3a6-governance-authority-triggers-monetisation-lifecycle) (Issue ID SIMPL-6701)

### Detailed requirements

- [3A.1 - Registration of onboarding request](bp3a1-onboarding-new-data-space-participant-registration-onboarding-request.md)
- [3A.2 - Review of the onboarding request](bp3a2-onboarding-new-data-space-participant-review-onboarding-request.md)
- [3A.3 - Attribute placement during onboarding](bp3a3-onboarding-new-data-space-participant-attribute-placement-during-onboarding.md)
- [3A.4 - Finalizing onboarding](bp3a4-onboarding-new-data-space-participant-finalizing-onboarding.md)
- [3A.5 - Applicant agrees to the applicable monetisation model](bp3a5-applicant-agrees-applicable-monetisation-model.md)
- [3A.6 - Governance Authority triggers the monetisation lifecycle](bp3a6-governance-authority-triggers-monetisation-lifecycle.md)

## Outcomes

- **Participant onboarded** — the _Participant_ onboarding has been completed and the _Participant_ is fully onboarded.
- **Participant onboarding rejected** — the _Participant_ onboarding has been rejected and cannot join the data space.
