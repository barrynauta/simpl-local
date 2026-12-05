# ADR-001: Who refuses an offboarded participant at the connector

Adapted from the Simpl-Open architecture decision template (`adr/template.md`, EUPL 1.2), as in the spec factory's `ADR.md`.

## 1. Context and scope

### 1.1 Metadata

| Field | Value |
|---|---|
| Id | ADR-001 (AD-26 in ARCHITECTURE.md §8) |
| Title | Who refuses an offboarded participant at the connector |
| Author(s) | architect (AI-drafted); approver: Barry Nauta |
| Date | 2026-12-05, revised after review CE1 to CE16 |
| Status | Option B chosen by the approver, validation pending. Parts (a) to (c) are assumed until their owners answer O10 to O12 |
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

The approver decides for this experiment. Each part touches components of other owners: (a) the IAA owners (O10), (b) the connector and IAA owners (O11), (c) the contract-billing owners (O12). Until they answer, each part is an assumption, handled like O1 and O2.

## 4. Considered options

- **A. Keep the current design.** Rely on revocation alone (AD-05, AD-23). No change. It holds only if connector traffic passes the OCSP check (O10, unproven). It has no second line: a cached proof or a missed revocation leaves the connector open for the proof lifetime or longer.
- **B. Revocation plus a membership check in the connector (chosen).** Revocation stays the main lock (a). Second line (b): the connector's Simpl policy extension refuses a counterparty without identity attributes. Two ways to feed it:
  - **B1 (preferred):** the attribute source the connector already reads returns no attributes for a participant that is not Active. No new call on the data path; the off-boarding needs no extra step, because the status is already set.
  - **B2 (fallback if the source cannot filter, O11):** the extension also reads the participant status from the Identity Provider, with the same cache.
- **C. A deny list at the network edge.** Each agent's gateway blocks the hosts of offboarded participants. Works without connector changes, but host names change, an agent can run elsewhere (AD-19), and every agent needs the list pushed and kept current.
- **D. A connector release that can terminate agreements.** Upgrade so that the off-boarding ends the agreements in the connector itself. Solves the FINALIZED limit, but not the refusal of new requests. It is a larger change of a reused component and does not exist for EDC 1.1.3.
- **E. The governance authority pushes a status notice to every agent.** Each connector keeps its own list of excluded participants. Fast, but needs a new message and delivery to every agent, with the same roll-out as B and more moving parts.

## 5. Comparison

| Driver | A | B (B1) | C | D | E |
|---|---|---|---|---|---|
| Security, defence in depth | one lock, unproven | two locks | two locks, weak second | does not refuse new requests | two locks |
| Architectural fit | full | uses existing attributes | outside the trust model | larger change of a reused component | new message flow |
| Availability and load | no change | no new call (B1) | no change | no change | new delivery path |
| Roll-out | none | one extension release on every agent | gateway config on every agent | connector upgrade everywhere | extension and consumer on every agent |
| Testability | needs IAA on | black box | black box | black box | black box |

B gives two locks with no new call on the data path. A is the cheapest but rests on one unproven lock. D is worth doing later for the FINALIZED limit, but does not answer this question.

## 6. Outcome

**Option B, fed by B1; B2 only if O11 says the source cannot filter.** Consequences:

1. **A defined refusal.** A counterparty without identity attributes gets `403` in the DSP error, before the connector answers or sends anything. An empty attribute set is a refusal, never a null pointer error.
2. **Old agreements become unusable.** The check runs at transfer start, so an agreement with a counterparty that is not Active cannot start a transfer. The Contract Manager shows it as ended, `endReason` PARTICIPANT_OFFBOARDED (O12). The connector keeps it FINALIZED (known limit).
3. **Time bound.** The connector caches attributes at most 5 minutes, which gives OB-R17's bound. The revocation lock is bounded by the proof lifetime (SEC-18).
4. **Availability.** When the attribute source does not answer, the connector refuses at once instead of waiting. For Active participants this is the same dependency the connector already has today; B2 would add one, which is why B1 is preferred.
5. **Load.** B1 adds no call. B2 adds one status read per counterparty per cache period.
6. **Roll-out.** A connector not yet on the release with the extension does not refuse; until every agent runs it, only the revocation lock protects it. The release is rolled out like the Contract Manager of OFFB-30 (OFFB-31).
7. **Cache.** No active invalidation: the 5-minute expiry is the only refresh. A shorter bound needs option E.

## 7. Open points

- O10 (IAA owners): does connector protocol traffic pass the Tier 2 mTLS check with OCSP today?
- O11 (connector and IAA owners): where does the extension read the attributes, can the source filter by status, cache time, `403` in the DSP error?
- O12 (contract-billing owners): can the Contract Manager show the ended reason while the connector keeps the agreement FINALIZED?
