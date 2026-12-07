# ADR-002: Off-boarding as participant life cycle; enforcement through credential revocation

Adapted from the Simpl-Open architecture decision template (`adr/template.md`, EUPL 1.2), as in the spec factory's `ADR.md`, in the same form as [ADR-001](ADR-001-connector-enforcement.md).

## 1. Context and scope

### 1.1 Metadata

| Field | Value |
|---|---|
| Id | ADR-002 (AD-27 in ARCHITECTURE.md §8) |
| Title | Off-boarding as participant life cycle; enforcement through credential revocation |
| Author(s) | architect (AI-drafted); decider: Barry Nauta |
| Date | 2026-12-07 |
| Status | **Proposed** for owner review. Barry asked for it (7 Dec 2026); it becomes accepted when he approves it after the owners of the Identity Provider (IAA) and the connector have answered O13 to O15 |
| Baseline entries affected | none (no standard adopted, changed or retired) |
| Scope | one process: off-boarding; moves the component boundary of off-boarding and defers six stories |
| Related process steps and requirements | BP-OB.02 to BP-OB.05; OB-R02, OB-R03, OB-R04, OB-R05, OB-R06, OB-R08, OB-R09, OB-R10, OB-R17 |
| Related non-functional requirements | security: SEC-06, SEC-17, SEC-18 |
| Relation to other ADRs | Partly supersedes ADR-001 (see §7) |

### 1.2 Problem statement and context

The factory built the Offboarding service and its UI (18 stories) and stubbed 13 stories in other components. Those 13 stories are changes in components that other teams own: the Identity Provider, the Catalogue, the Contract Manager, Onboarding, Users and Roles, and the connector of every participant agent. They are most of the cost of the change request, and they show a coupling that off-boarding should not need. They have four different causes:

| Cause | Stories | Coupling? |
|---|---|---|
| The **owner of the participant** must know its status: a life-cycle status, a status change, no new credentials | OFFB-13, OFFB-14, OFFB-15 (Identity Provider) | No. This is the core of off-boarding. It looks like a change in another component only because off-boarding was designed as a separate service. |
| **Synchronous pre-checks**: the Offboarding service asks each component how many active contracts and active resource descriptions remain, and to reach every agent it first needs the agents recorded | OFFB-21 (Catalogue), OFFB-23, OFFB-24 (Contract Manager), OFFB-30 (every agent), plus OFFB-16, OFFB-17 (Identity Provider records the agents) | Yes, of this design. Calls into four components and into every agent, behind its Tier 2 gateway. |
| **Enforcement in every component**: the Catalogue refuses to publish, every connector refuses the participant | OFFB-22 (Catalogue), OFFB-31 (every connector) | Not of off-boarding. If every component verified the status of the credential it is shown, revocation alone would be enough. That they do not is a gap in credential verification that exists today. |
| **Tier 1 accounts** not tied to the participant | OFFB-28 (Onboarding), OFFB-29 (Users and Roles) | Yes, of the identity model. Accounts are not grouped per participant, so off-boarding has to find and disable them one by one. |

The demo of 5 December 2026 (ADR-001 §1.2) showed the third cause at work: after off-boarding, the provider's EDC connector still answered catalogue requests, and its own requests failed only through an accidental error. EDC 1.1.3 has no check of credential status (no status list, no OCSP on connector traffic), and it cannot end an agreement.

The requested scope is smaller than this design. On 20 to 29 May 2026 the programme set it out (Dominique Roelants, mail "Offboarding Service Scope, Updated proposal"): the Governance Authority performs the prerequisite checks (no active contracts, no published resource descriptions) **by hand** before it triggers the off-boarding; the off-boarding itself revokes the credentials, sets the status Offboarded, and ensures no new credentials can be created for the participant. She called this "not a full offboarding process" but a sufficient starting point.

### 1.3 Scope and non-scope

In scope: where the off-boarding logic lives, how other components learn the new status, how the pre-checks are done in the first release, and what the enforcement relies on.
Not in scope: the design of credential verification in each component (it becomes its own security issue, §6 point 3); ending agreements in EDC (ADR-001 option D, later); the UI screens, which stay as built.

## 2. Capability context

| Capability | Description | Related process steps | Importance | Domains affected |
|---|---|---|---|---|
| Participant management, life cycle | Onboarding, status, off-boarding of a participant | BP-OB.01 to BP-OB.05 | high | business, application |
| Trust and identity | Credentials, revocation, status of a credential | BP-OB.05 | critical | security |
| Catalogue, contract management, data exchange | Publishing, agreements, transfers | BP-OB.02, BP-OB.03 | high | application |

## 3. Decision drivers

- **Loose coupling:** off-boarding should not need a change in every component that holds participant data.
- **Ownership:** the component that owns the participant owns its status and its life cycle.
- **Security:** an offboarded participant must not act in the data space (OB-R06), and the defence must not depend on every component being told.
- **Requested scope first:** the first release does what the programme asked (May 2026), no more.
- **Cost and roll-out:** as few changes in other teams' components and release trains as possible.
- **Testability:** each part can be tested black box in the component that owns it.

## 4. Considered options

- **A. Keep the orchestrator (the current design).** A separate Offboarding service calls the Identity Provider, the Catalogue, the Contract Manager and every agent; every component adds its own status check (OFFB-13 to OFFB-17, OFFB-21 to OFFB-24, OFFB-28 to OFFB-31). Complete, but couples off-boarding to five components and every agent, and puts most of the cost outside off-boarding.
- **B. Life cycle in the participant registry, an event, and revocation as the lock (chosen).** Off-boarding becomes an operation of the participant life cycle in the component that owns the participant (the Identity Provider of IAA, or its participant registry). It sets the status, refuses new credentials, revokes the credentials, and publishes a `ParticipantStatusChanged` event. The Governance Authority confirms that it did the pre-checks by hand, as requested. Components that care subscribe to the event; nobody is called by off-boarding. Enforcement rests on revocation: every component that accepts a credential must verify its status, which is raised as a separate security fix because it is a gap today regardless of off-boarding.
- **C. B, plus an event-fed read model for the pre-checks (later step).** When the hand checks become a burden, a read model fed by events of the Catalogue and the Contract Manager answers "active contracts" and "active resource descriptions" per participant. The Offboarding operation reads that model, not the components.

## 5. Comparison

| Driver | A | B | C |
|---|---|---|---|
| Loose coupling | calls into 4 components and every agent | one component plus an event | one component plus an event and a read model |
| Ownership | status owned by the registry, logic outside it | logic and status in the owner | as B |
| Security | depends on every component adding a check | depends on credential verification everywhere (separate fix) | as B |
| Requested scope | goes beyond it (automatic checks) | matches it | goes beyond it, by choice, later |
| Cost and roll-out | 13 stories in other components, every agent | about 3 stories in one component, plus the security fix | B plus read model and event producers |
| Testability | needs stubs of 5 components | black box in one component | as B, plus the read model |

## 6. Outcome

**Option B now; option C as a later step when the hand checks become a burden.** Consequences:

1. **The component boundary moves.** The off-boarding logic and its status live in the participant registry or Identity Provider. OFFB-13, OFFB-14 and OFFB-15 stay: they are the core, now internal to the owner. The Offboarding service stories OFFB-1 to OFFB-12 and the UI stories keep their outcome but are to be rehomed in that component; whether a separate deployable stays is a question for the IAA owners (O13).
2. **Six stories are deferred.** OFFB-16, OFFB-17, OFFB-21, OFFB-23, OFFB-24 and OFFB-30 are deferred by this ADR. Their criteria are kept, marked retired by ADR-002, and come back only with option C. The automatic checks of OFFB-5, OFFB-6 and OFFB-7 are replaced, for the first release, by the Governance Authority's confirmation that it did the checks by hand; the rewording of those stories waits until this ADR is accepted.
3. **Enforcement through revocation; a separate security issue.** OFFB-22 and OFFB-31 stop being off-boarding stories. The Catalogue and every connector become consumers of credential status: they must refuse a suspended or revoked credential. EDC 1.1.3 lacks a status-list or OCSP check on connector traffic, so this is raised as its own security issue on credential verification (O14), to be fixed whether or not off-boarding is built. The event lets a component react sooner, but is not the lock.
4. **Tier 1 accounts become an identity-model change.** OFFB-28 and OFFB-29 are replaced by one change: Tier 1 accounts of a participant live under a Keycloak organisation per participant, so off-boarding disables the organisation and every account under it in one step (O15). Until then the accounts are disabled by hand from a list the registry gives.
5. **A new event.** `ParticipantStatusChanged` (participant id, old status, new status, time) is published on the existing Kafka bus on every status change. Its AsyncAPI is added when the ADR is accepted.
6. **Cost picture.** The cross-component work of the change request shrinks from 13 stories to about 3 in one component, plus the credential verification fix, which is a pre-existing gap and not an off-boarding cost.

## 7. Relation to ADR-001

- **Stays:** part (a) of ADR-001, revocation as the main lock. ADR-002 makes it the only required lock and asks that it work everywhere (§6 point 3).
- **Superseded:** part (b) of ADR-001, the membership check in every connector's Simpl policy extension that reads the participant status (B2, I9 called by connectors). That is a per-component status check of the kind this ADR removes. If a second line is still wanted, it reacts to the `ParticipantStatusChanged` event instead of calling the Identity Provider per counterparty, which also removes the availability dependency of ADR-001 §6 point 4.
- **Unchanged:** ADR-001's known limit that an agreement stays FINALIZED in EDC 1.1.3 (option D later), and O12.

## 8. Open points

- O13 (IAA owners): can off-boarding live in the participant registry or Identity Provider as an operation of the participant life cycle, and can it publish `ParticipantStatusChanged` on the Kafka bus?
- O14 (connector owners, IAA owners; raised as a separate security issue): can every connector and the Catalogue verify the status of a credential (status list or OCSP) on each request, and in which EDC release?
- O15 (IAA owners, Users and Roles owners): can Tier 1 accounts be grouped under a Keycloak organisation per participant, created by Onboarding, so that one disable covers them all?
