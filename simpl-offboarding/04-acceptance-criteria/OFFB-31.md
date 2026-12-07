# OFFB-31: [Enabler] Every connector refuses a participant that is not Active
- Status: Draft
- Type: Story
- Created: 2026-12-05
- Source: demo of 5 Dec 2026 (simpl-demo/real-stack, act 4); OB-R17, AD-26, ADR-001; revised after review CE1 to CE16 and re-check CN1 to CN9

## Description and acceptance criteria

**As a** participant of the data space,  
**I want** my connector to refuse new requests, negotiations and transfers with a participant that is leaving or has left,  
**so that** such a participant can neither get data from me nor keep offering me data.

Traces to: OB-R06, OB-R17, AD-26, ADR-001, I9, O10, O11

### How

Have my connector refuse every new catalogue request, negotiation and transfer start with a participant that is Offboarding or Offboarded, in both directions, including on agreements made before its off-boarding.

### Notes

- the change sits in the Simpl policy extension of the EDC connector on every participant agent, which reads the counterparty's participant status through I9 (AD-26 (b), assumed until O11 is answered). Like OFFB-30 it is roll-out work for every participant, so its criteria check the deployed connector. Test configuration: status cache time 5 minutes (the bound of OB-R17), status read time limit 2 seconds; unless a criterion says otherwise, C's cache holds no entry for the counterparty. Within the cache time after a status change the outcome is not specified; AC12 checks the bound. These criteria test the second lock only: on a stack with IAA bypassed the revocation lock (AD-26 (a), O10) is not exercised. Not covered, by design: transfers already running at the status change (step 2 §9), the off-boarded participant's own connector, how the Contract Manager shows such an agreement (O12), and a participant that never held a credential (A18: it has no connector).

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R17, AD-26  
**Given** participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler  
**When** the connector of P sends a catalogue request to the connector of C  
**Then** the connector of C answers 403 in the DSP error  
**And** no offering is returned

**AC2 (main)**  
Traces to: OB-R17, AD-26  
**Given** participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler  
**When** the connector of P sends a contract request for an offering of C  
**Then** the connector of C answers 403 in the DSP error  
**And** no negotiation of C is left in state REQUESTED

**AC3 (main)**  
Traces to: OB-R17, AD-26  
**Given** participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler  
**When** C asks its own connector for the catalogue of the connector of P  
**Then** the connector of C answers C with 403  
**And** the connector of P receives no request (checked in the log of a proxy in front of it)

**AC4 (main)**  
Traces to: OB-R17, AD-26  
**Given** participant P is Offboarded, C holds an offering of P from a catalogue answer received before the off-boarding, and participant C is Active and runs the connector release that includes this enabler  
**When** C asks its own connector to start a negotiation for that offering  
**Then** the connector of C answers C with 403  
**And** the connector of P receives no request

**AC5 (main)**  
Traces to: OB-R17, AD-26, ADR-001 §6.2  
**Given** agreement A with provider P and consumer C is recorded as ended in the Contract Manager of C and is still FINALIZED in both connectors, P was then offboarded by a normal off-boarding, and participant C is Active and runs the connector release that includes this enabler  
**When** C asks its own connector to start a transfer on A  
**Then** the connector of C answers C with 403  
**And** no transfer process of C is left in state REQUESTED

**AC6 (main)**  
Traces to: OB-R16, OB-R17, AD-20, AD-26  
**Given** agreement B with provider C and consumer P was still active in the Contract Manager of C when P was offboarded by a forced off-boarding, and participant C is Active and runs the connector release that includes this enabler  
**When** the connector of P sends a transfer request on B to the connector of C  
**Then** the connector of C answers 403 in the DSP error  
**And** no transfer process of C is started

**AC7 (main)**  
Traces to: OB-R17, AD-19, AD-26  
**Given** participant P is Offboarded and runs two agents, agent-a.example and agent-b.example, and participant C is Active and runs the connector release that includes this enabler  
**When** each of the two connectors of P sends a contract request to the connector of C  
**Then** the connector of C answers 403 in the DSP error to both

**AC8 (main)**  
Traces to: OB-R07, OB-R17, AD-26  
**Given** participant P is Offboarding because its last attempt ended INTERRUPTED, and participant C is Active and runs the connector release that includes this enabler  
**When** the connector of P sends a contract request to the connector of C  
**Then** the connector of C answers 403 in the DSP error

**AC9 (main)**  
Traces to: OB-R17, AD-26  
**Given** participant D is Active, and participant C is Active and runs the connector release that includes this enabler  
**When** the connector of D sends a catalogue request and then a contract request for an offering of C  
**Then** the catalogue request gets 200 with the offerings of C  
**And** the contract request gets 200 and the negotiation of C is in state REQUESTED or later, not TERMINATED

**AC10 (corner)**  
Traces to: OB-R17, AD-22, AD-26 (demo finding of 5 Dec 2026)  
**Given** participant X is Active and has no identity attributes, participant C is Active and runs the connector release that includes this enabler, and C publishes an offering whose access policy allows every participant  
**When** the connector of X sends a catalogue request to the connector of C  
**Then** the connector of C answers 200 with that offering within its request time limit  
**And** a catalogue request of participant D right after it still gets 200

**AC11 (corner)**  
Traces to: OB-R17, AD-26 (b)  
**Given** participant C is Active and runs the connector release that includes this enabler, and the test stack makes the Identity Provider unreachable from C  
**When** the connector of an Offboarded participant P sends a contract request to the connector of C  
**Then** the connector of C answers 403 in the DSP error within 3 seconds (status time limit 2 seconds plus margin)  
**And** no negotiation of C is left in state REQUESTED

**AC12 (corner)**  
Traces to: OB-R17, AD-26 (b)  
**Given** participant C is Active and runs the connector release that includes this enabler, C's cache holds P as Active from a request at time T0, and P becomes Offboarded at time T1  
**When** the connector of P sends a contract request to the connector of C at T1 plus the status cache time of the test configuration  
**Then** the connector of C answers 403 in the DSP error
