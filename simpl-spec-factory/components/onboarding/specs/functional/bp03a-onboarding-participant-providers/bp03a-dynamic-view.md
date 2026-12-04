<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [BP03A - Onboarding of a new data space Participant (Providers & Consumers)](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/bp03a-onboarding-participant-providers?ref_type=heads) / Dynamic view
</div>

# BP03A Dynamic View

## Source

> **See also: [Business process overview](./README.md)** — narrative description of this business process, including actors, prerequisites, outcomes, and the full hierarchy of sub-processes.

Extracted from functional-and-technical-architecture-specifications.md, section 4.2.2.

---

## Trace

A new participant — whether a data provider, application provider, infrastructure provider, or consumer — joins a data space through a six-step sequence involving the Governance Authority, the participant's own agent, and the identity infrastructure.

**Step 1 — Applicant creates an onboarding request**

The applicant participant registers in the onboarding platform, with optional terms and conditions acceptance depending on Governance Authority agent configurations. After the Applicant provides information about the organisation and the participant's role in the Data Space (consumer or data/infrastructure/application provider).  Credentials are created in the Governance Authority Tier1 Authentication provider through the Users&Roles component. After the credentials have been created and stored in Tier1 User Database, the onboarding component creates an onboarding request with the status IN PROGRESS.

![BP03A step 1 — create onboarding request](./media/bp03a-step1-create-request.jpeg)
*Figure: Applicant creates credentials and initiates the onboarding request.*

**Step 2 — Applicant submits the onboarding request**

Using the temporary credentials, the applicant logs in to the Onboarding Frontend and fills in the onboarding form, including mandatory documents. A comment channel is available for communication with the Governance Authority. Once all required information is provided, the applicant submits the request for review.

![BP03A step 2 — submit onboarding request](./media/bp03a-step2-submit-request.jpeg)
*Figure: Applicant logs in and submits the completed onboarding request.*

> Note: Integration with the Simpl-Open notification service is not yet included in the current release.

**Step 3 — Governance Authority reviews the request**

A Governance Authority representative reviews the submitted request and decides to: (a) APPROVE the request and proceed to credential creation, (b) REQUEST A REVIEW — returning it to the applicant for additional documents, or (c) REJECT the request, ending the process. Upon approval, the Onboarding component creates the participant record and saves the participant's identity attributes in the Security Attributes Provider.

![BP03A step 3 — review onboarding request](./media/bp03a-step3-review-request.jpeg)
*Figure: Governance Authority reviews and approves or rejects the onboarding request.*

**Step 4 — Applicant creates a keypair**

Once approved, the applicant representative generates a Tier 2 keypair inside the participant agent and stores it there securely.

![BP03A step 4 — create keypair](./media/bp03a-step4-create-keypair.jpeg)
*Figure: Applicant generates and stores a Tier 2 keypair within their agent.*

**Step 5 — Applicant triggers credential creation**

The applicant sends the public key (as a Certificate Signing Request) to the Governance Authority. The Onboarding component invokes the Identity Provider to create a Tier 2 identity credential. After creation, the applicant can download the credential.

![BP03A step 5 — trigger credential creation](./media/bp03a-step5-trigger-credential.jpeg)
*Figure: Public key submitted; Identity Provider issues the Tier 2 identity credential.*

**Step 6 — Applicant installs credentials**

The participant installs the downloaded credential and previously generated keypair inside their Simpl-Open Agent. The Tier 1 public key is sent to the Governance Authority via Tier 2 communication, completing the onboarding process.

![BP03A step 6 — install credentials](./media/bp03a-step6-install-credential.jpeg)
*Figure: Participant installs identity credentials in their agent, completing onboarding.*

> Note: Integration with the Simpl-Open notification service is not yet included in the current release.

---

## Participants

- [**tier-1-authentication-provider**](https://code.europa.eu/simpl/simpl-open/security/access-control-and-trust/authentication-provider-federation/tier-1-authentication-provider) — Tier 1 Authentication Provider (issues temporary credentials; stores Tier 1 user identities)
- [**fe-users-roles**](https://code.europa.eu/simpl/simpl-open/governance/participant-management/user-roles/fe-users-roles) — Users & Roles (creates credentials in the Tier 1 provider; manages role assignment)
- [**onboarding**](https://code.europa.eu/simpl/simpl-open/governance/participant-management/onboarding/onboarding) — Onboarding (manages request lifecycle; triggers credential creation)
- [**security-attributes-provider**](https://code.europa.eu/simpl/simpl-open/security/access-control-and-trust/security-attribute-provider-federation/security-attributes-provider) — Security Attributes Provider (stores participant identity attributes on approval)
- [**identity-provider**](https://code.europa.eu/simpl/simpl-open/security/access-control-and-trust/identity-provider-federation/identity-provider) — Identity Provider (issues the Tier 2 identity credential)
