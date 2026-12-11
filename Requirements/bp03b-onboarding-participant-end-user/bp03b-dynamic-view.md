<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [BP03B - Onboarding of a new data space Participant End-User](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/bp03b-onboarding-participant-end-user?ref_type=heads) / Dynamic view
</div>

# BP03B Dynamic View

> **TODO:** Participant references at the bottom point to repositories outside `business-processes`. Those targets don't resolve from inside this repo; replace with absolute `code.europa.eu` URLs once the target repos exist, or remove if no longer accurate.

## Source

> **See also: [Business process overview](business-process.md)** — narrative description of this business process, including actors, prerequisites, outcomes, and the full hierarchy of sub-processes.


---

## Trace

After a participant has been onboarded (BP03A), a Simpl-Open administrator must configure the Users & Roles module so that end users can log in and operate within the agent. The process has three stages.

**Stage 1 — Configure roles**

A Simpl-Open administrator logs into the participant's agent and defines the roles that will be available within that agent. Roles determine what actions end users are permitted to perform.

**Stage 2 — Federate the identity provider (optional)**

If the participant uses an existing organisational identity system, the administrator can federate the local Identity Provider with the Authentication Provider module of the Simpl-Open Agent. This federation ensures that existing users' identities are recognised and managed consistently.

**Stage 3 — Manage end users**

Administrators create end users directly within Simpl-Open or connect existing users through IdP Federation. Every end user must be assigned one or more roles corresponding to their duties before they can use Simpl-Open functionality.

![BP03B sequence diagram](media/bp03b-sequence.png)
*Figure: Sequence of interactions for configuring users and roles within a participant agent.*

---


- [**tier-1-authentication-provider**](https://code.europa.eu/simpl/simpl-open/security/access-control-and-trust/authentication-provider-federation/tier-1-authentication-provider) — Tier 1 Authentication Provider (issues temporary credentials; stores Tier 1 user identities)
- [**fe-users-roles**](https://code.europa.eu/simpl/simpl-open/governance/participant-management/user-roles/fe-users-roles) — Users & Roles (creates credentials in the Tier 1 provider; manages role assignment)


