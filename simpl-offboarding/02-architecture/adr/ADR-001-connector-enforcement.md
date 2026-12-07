# ADR-001: Who refuses an offboarded participant at the connector

Adapted from the Simpl-Open architecture decision template (`adr/template.md`, EUPL 1.2), as in the spec factory's `ADR.md`.

## 1. Context and scope

### 1.1 Metadata

| Field | Value |
|---|---|
| Id | ADR-001 (AD-26 in ARCHITECTURE.md §8) |
| Title | Who refuses an offboarded participant at the connector |
| Author(s) | architect (AI-drafted); approver: Barry Nauta |
| Date | 2026-12-05, revised after review CE1 to CE16 and re-check CN1 to CN4 |
| Status | Option B chosen by the approver, fed by B2; validation pending. Parts (a) and (b) are assumed until their owners answer O10 and O11 |
| Superseded in part | Part (b), the status read by every connector, is superseded by [ADR-002](ADR-002-offboarding-as-participant-life-cycle.md) once that is accepted (proposed 7 Dec 2026); part (a), revocation as the main lock, stays |
| Baseline entries affected | none (no standard adopted, changed or retired) |
| Scope | one process: off-boarding; touches the connector of every participant agent |
| Related process steps and requirements | BP-OB.05 (revoke and set Offboarded), OB-R06, OB-R07, OB-R17 |
| Related non-functional requirements | security: SEC-06, SEC-17, SEC-18 |

### 1.2 Problem statement and context

OB-R06 says an offboarded participant cannot act in the data space. The design reaches that through its credentials: they are suspended and revoked (AD-05, AD-23), and other agents see this through OCSP (SEC-17, SEC-18). Nothing in the design names the component that turns away the participant's **connector**, or says what happens to an agreement it still holds.

The demo of 5 December (simpl-demo/real-stack, act 4) showed the gap. It ran the published R4.1 stack with IAA bypassed:

- after off-boarding, a catalogue request to the provider's EDC connector still got HTTP 200 with its offerings;
- the provider's own new negotiation and transfer stayed REQUESTED, not because of a refusal, but because the other connector failed on the empty identity attributes (a null pointer error);
- EDC 1.1.3 cannot end or delete a contract agreement (DELETE answers 405). An agreement the Contract Manager counts as ended is still FINALIZED in both connectors.

With IAA on, revocation may already stop part of this traffic. That is not proven (O10).

### 1.3 Scope and non-scope

In scope: connector catalogue requests, contract negotiations and transfer starts between the connector of an Active participant and a participant that is Offboarding or Offboarded, in both directions; agreements made before the off-boarding.
Not in scope: transfers already running when the status changes (they end by their own protocol, §9 of ARCHITECTURE.md); the off-boarded participant's own connector (nobody can make it refuse); Tier 1 screens; data already shared.

## 2. Capability context

| Capability | Description | Related process steps | Importance | Domains affected |
|---|---|---|---|---|
| Participant management, off-boarding | Removing a participant for good | BP-OB.05 | high | business, security |
| Data exchange (connector) | Catalogue, negotiation and transfer between participants | none in this process | critical | application, security |
| Trust and identity | Credentials, revocation, identity attributes | BP-OB.05 | critical | security |

## 3. Decision drivers

- **Security:** an offboarded participant must not obtain data, and must not be able to keep offering it.
- **Architectural fit:** use the trust model that exists (credentials, OCSP, identity attributes); no new central component in the data path.
- **Defence in depth:** a missed revocation or a cached proof must not reopen the door.
- **Availability and load:** no new call per request on the data path if it can be avoided; Active participants must not be blocked more than today.
- **Roll-out:** the change should be one release of a Simpl extension, not a new connector.
- **Testability:** the refusal must be visible black box, as a defined answer.

### 3.1 Governance check

The approver decides for this experiment. Each part touches components of other owners: (a) the IAA owners (O10), (b) the connector and IAA owners (O11). Until they answer, each part is an assumption, handled like O1 and O2. Whether the Contract Manager should show the end (O12) is left to its owners and not assumed.

## 4. Considered options

- **A. Keep the current design.** Rely on revocation alone (AD-05, AD-23). No change. It holds only if connector traffic passes the OCSP check (O10, unproven). It has no second line: a cached proof or a missed revocation leaves the connector open for the proof lifetime or longer.
- **B. Revocation plus a membership check in the connector (chosen).** Revocation stays the main lock (a). Second line (b): the connector's Simpl policy extension refuses a counterparty without identity attributes. Two ways to feed it:
  - **B1:** the attribute source the connector already reads returns no attributes for a participant that is not Active. Rejected after the re-check (CN1 to CN3): AD-22 derives a participant's roles from the same attributes, and "no attribute" means both roles, so a repeat attempt would change which checks run (OB-R14); an Active participant without attributes would be refused; and the attribute source does not own the status (AD-02), so it would need a status read anyway.
  - **B2 (chosen):** the extension reads the participant status from the Identity Provider through the existing status-only read (I9, getParticipantStatus), cached at most 5 minutes. Attributes stay as they are.
- **C. A deny list at the network edge.** Each agent's gateway blocks the hosts of offboarded participants. Works without connector changes, but host names change, an agent can run elsewhere (AD-19), and every agent needs the list pushed and kept current.
- **D. A connector release that can terminate agreements.** Upgrade so that the off-boarding ends the agreements in the connector itself. Solves the FINALIZED limit, but not the refusal of new requests. It is a larger change of a reused component and does not exist for EDC 1.1.3.
- **E. The governance authority pushes a status notice to every agent.** Each connector keeps its own list of excluded participants. Fast, but needs a new message and delivery to every agent, with the same roll-out as B and more moving parts.

## 5. Comparison

| Driver | A | B (B2) | C | D | E |
|---|---|---|---|---|---|
| Security, defence in depth | one lock, unproven | two locks | two locks, weak second | does not refuse new requests | two locks |
| Architectural fit | full | uses existing attributes | outside the trust model | larger change of a reused component | new message flow |
| Availability and load | no change | one status read per counterparty per 5 minutes; new dependency on the Identity Provider | no change | no change | new delivery path |
| Roll-out | none | one extension release on every agent | gateway config on every agent | connector upgrade everywhere | extension and consumer on every agent |
| Testability | needs IAA on | black box | black box | black box | black box |

B gives two locks with an interface that exists (I9) and a bounded load. A is the cheapest but rests on one unproven lock. D is worth doing later for the FINALIZED limit, but does not answer this question.

## 6. Outcome

**Option B, fed by B2.** Consequences:

1. **A defined refusal.** A counterparty that is not Active gets `403` in the DSP error, before the connector answers or sends anything. An empty identity-attribute set is not a refusal by itself (AD-22 allows it), and never causes an error of the connector's own.
2. **Old agreements become unusable.** The check runs at transfer start, so an agreement with a counterparty that is not Active cannot start a transfer. The connector keeps it FINALIZED, and the Contract Manager is not changed (known limit; O12 asks its owners whether to show the end).
3. **Time bound.** The connector caches status answers at most 5 minutes, which gives OB-R17's bound; the status changes in the same call that sets it (AD-02). The revocation lock is bounded by the proof lifetime (SEC-18).
4. **Availability.** Every connector now depends on the Identity Provider. When the status cannot be read within 2 seconds, the connector refuses at once instead of waiting; counterparties already in the cache are not affected. An Identity Provider outage longer than the cache time therefore stops new exchanges between Active participants too. That is the price of the second lock; the alternative is fail open, which would reopen the gap.
5. **Load.** One status read per counterparty per cache period per connector.
6. **Roll-out.** A connector not yet on the release with the extension does not refuse; until every agent runs it, only the revocation lock protects it. The release is rolled out like the Contract Manager of OFFB-30 (OFFB-31).
7. **Cache.** No active invalidation: the 5-minute expiry is the only refresh. A shorter bound needs option E.

## 7. Open points

- O10 (IAA owners): does connector protocol traffic pass the Tier 2 mTLS check with OCSP today?
- O11 (connector and IAA owners): can the extension call I9 with a service token, does it know the counterparty's participant id, cache time, `403` in the DSP error?
- O12 (contract-billing owners, suggestion only): should the Contract Manager show the end of such an agreement?
