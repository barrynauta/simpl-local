# ADR-001: Who refuses an offboarded participant at the connector

Adapted from the Simpl-Open architecture decision template (`adr/template.md`, EUPL 1.2), as in the spec factory's `ADR.md`.

## 1. Context and scope

### 1.1 Metadata

| Field | Value |
|---|---|
| Id | ADR-001 (AD-26 in ARCHITECTURE.md §8) |
| Title | Who refuses an offboarded participant at the connector |
| Author(s) | architect (AI-drafted, recommendation accepted by the approver) |
| Date | 2026-12-05 |
| Status | Proposed: the approver chose option B on 5 Dec 2026; validation and the owners' answers (O10) are pending |
| Baseline entries affected | none (no standard adopted, changed or retired) |
| Scope | one process: off-boarding; touches the connector layer of every participant agent |
| Related process steps and requirements | BP-OB.05 (revoke and set Offboarded), OB-R06, OB-R17 (new) |
| Related non-functional requirements | security (SEC-17, SEC-18, SEC-19) |

### 1.2 Problem statement and context

OB-R06 says an offboarded participant cannot act in the data space. The design reaches that through its credentials: they are suspended and revoked (AD-05, AD-23), and other agents see the revocation through OCSP (SEC-17, SEC-18). Nothing in the design names the component that turns away the participant's **connector**, or says what happens to an agreement it still holds.

The demo of 5 December (simpl-demo/real-stack, act 4) showed the gap. It ran the published R4.1 stack with IAA bypassed:

- after off-boarding, a catalogue request to the provider's EDC connector still got HTTP 200 with its offerings;
- the provider's own new negotiation and transfer stayed REQUESTED. They did not stop because of a refusal, but because the other connector failed on the empty identity attributes (a null pointer error);
- EDC 1.1.3 cannot end or delete a contract agreement (DELETE answers 405), so an agreement "ended" before the off-boarding is still FINALIZED in both connectors.

With IAA on, revocation may already stop part of this traffic. That is not proven: it depends on whether connector protocol traffic (DSP) passes an mTLS check with OCSP, which is question O10.

### 1.3 Scope and non-scope

In scope: catalogue requests, contract negotiations and transfer starts between connectors, in both directions, for an Offboarded participant; agreements it still holds.
Not in scope: transfers already running at the moment of off-boarding (they end by their own protocol); Tier 1 screens (§9 known limits); deleting data already shared.

## 2. Capability context

| Capability | Description | Related process steps | Importance | Domains affected |
|---|---|---|---|---|
| Participant management, off-boarding | Removing a participant for good | BP-OB.05 | high | business, security |
| Data exchange (connector) | Catalogue, negotiation and transfer between participants | none in this process | critical | application, security |
| Trust and identity | Credentials, revocation, identity attributes | BP-OB.05 | critical | security |

## 3. Decision drivers

- **Security:** an offboarded participant must not obtain data, and must not be able to keep offering it.
- **Architectural fit:** use the trust model that exists (credentials, OCSP, identity attributes); no new central component in the data path.
- **Defence in depth:** one missed revocation or a cached proof must not reopen the door.
- **Integration complexity:** the connector is a reused component (Simpl fork of EDC); a change should stay in a Simpl extension.
- **Testability:** the refusal must be visible black box, as a clear protocol error.

### 3.1 Governance check

The approver decides for this experiment. The IAA owners and the connector owners must confirm before go-live (O10), because the change sits in their components.

## 4. Considered options

- **A. Keep the current design.** Rely on revocation alone and assume all connector traffic passes mTLS with OCSP. No change. Not proven (O10); and the demo shows that, without it, nothing refuses the participant.
- **B. Revocation as the main lock, plus a membership check in the connector (chosen).** (1) Revocation stays the main lock, and the design states that connector protocol traffic must pass the Tier 2 mTLS check with OCSP. (2) As a second line, the Simpl policy extension of every connector checks the counterparty on every catalogue request, negotiation and transfer start: its identity attributes must be present and its participant status Active. Otherwise it refuses with a protocol error.
- **C. A deny list at the network edge.** The gateway of each agent blocks the offboarded participant's hosts. Crude: host names change, an agent can run elsewhere, and every agent needs the list pushed.
- **D. Membership check only.** Skip the reliance on revocation. Duplicates the trust model and leaves revoked credentials usable elsewhere.

## 5. Comparison

B is the only option that both uses the existing trust model and survives a missed revocation or a cached proof. A is cheapest but rests on an unproven assumption. C and D add operations or duplicate trust.

## 6. Outcome

**Option B.** Consequences:

1. **The refusal is a defined answer, never a crash or a hang.** An empty or missing identity-attribute set counts as "not a member" (the demo's null pointer error becomes a refusal).
2. **Old agreements become unusable.** The check runs at transfer start, so an agreement with an Offboarded counterparty cannot start a transfer. The Contract Manager shows such an agreement as ended by off-boarding, with reason `PARTICIPANT_OFFBOARDED`. The connector's own record stays FINALIZED, because EDC 1.1.3 has no terminate operation (known limit).
3. **Time bound.** The membership check sees the new status at once if it reads it live, or after its cache time. The proof lifetime (SEC-18) already bounds the revocation path. Both bounds are named in OB-R17.
4. **Fail closed.** If the status cannot be read, a new negotiation or transfer is refused. A catalogue request may be answered from a cache no older than the same bound.

## 7. Open points

- O10 (IAA and connector owners): does DSP traffic between connectors pass the Tier 2 mTLS check with OCSP today? Where does the Simpl EDC extension read the counterparty's identity attributes, and can it read the participant status there too?
