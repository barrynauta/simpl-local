# OFFB-31: [Enabler] Every connector refuses a participant that is not Active
- Status: Draft
- Type: Story
- Created: 2026-12-05
- Source: demo of 5 Dec 2026 (simpl-demo/real-stack, act 4); OB-R17, AD-26, ADR-001; revised after review CE1 to CE16

## Description and acceptance criteria

**As**

a participant of the data space

**I want** to

have my connector refuse every new catalogue request, negotiation and transfer start with a participant that is Offboarding or Offboarded, in both directions, including on agreements made before its off-boarding

**So that**

such a participant can neither obtain data from me nor keep offering me data, and my connector never crashes or waits on such a request.

Note: the change sits in the Simpl policy extension of the EDC connector on every participant agent, in the attribute source it reads, and in the Contract Manager for the reason it shows (AD-26, assumed until O10 to O12 are answered). Like OFFB-30 it is roll-out work for every participant, so its criteria check the deployed connector. Test configuration: the connector's attribute cache time is 5 minutes (the bound of OB-R17); unless a criterion says otherwise, C's cache holds no entry for the counterparty. Within the cache time after a status change the outcome is not specified; AC13 checks the bound. Not covered, by design: transfers already running at the status change (step 2 §9), the off-boarded participant's own connector, and a participant that never held a credential (A18: it has no connector).

Traces to: OB-R06, OB-R17, AD-26, ADR-001, O10, O11, O12

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R17, AD-26
# GIVEN participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler\
**When** the connector of P sends a catalogue request to the connector of C\
**Then** the connector of C answers 403 in the DSP error\
**And** no offering is returned

**AC2** (main)
Traces to: OB-R17, AD-26
# GIVEN participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler\
**When** the connector of P sends a contract request for an offering of C\
**Then** the connector of C answers 403 in the DSP error\
**And** no negotiation of C is left in state REQUESTED

**AC3** (main)
Traces to: OB-R17, AD-26
# GIVEN participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler\
**When** C asks its own connector for the catalogue of the connector of P\
**Then** the connector of C answers C with 403\
**And** the connector of P receives no request (checked in the log of a proxy in front of it)

**AC4** (main)
Traces to: OB-R17, AD-26
# GIVEN participant P is Offboarded, C holds an offering of P from a catalogue answer received before the off-boarding, and participant C is Active and runs the connector release that includes this enabler\
**When** C asks its own connector to start a negotiation for that offering\
**Then** the connector of C answers C with 403\
**And** the connector of P receives no request

**AC5** (main)
Traces to: OB-R17, AD-26, ADR-001 §6.2
# GIVEN agreement A between provider P and consumer C is recorded as ended in the Contract Manager of C and is still FINALIZED in both connectors, P was then offboarded by a normal off-boarding, and participant C is Active and runs the connector release that includes this enabler\
**When** C asks its own connector to start a transfer on A\
**Then** the connector of C answers C with 403\
**And** no transfer process of C is left in state REQUESTED

**AC6** (main)
Traces to: OB-R17, AD-26 (c), O12
# GIVEN agreement A as in AC5, and participant C is Active and runs the connector release that includes this enabler\
**When** C reads A through the agreement read of its Contract Manager\
**Then** the answer shows A as ended with endReason PARTICIPANT_OFFBOARDED

**AC7** (main)
Traces to: OB-R16, OB-R17, AD-20, AD-26
# GIVEN participant P was offboarded by a forced off-boarding while agreement B between P and C was still active in the Contract Manager of C, and participant C is Active and runs the connector release that includes this enabler\
**When** the connector of P sends a transfer request on B to the connector of C\
**Then** the connector of C answers 403 in the DSP error\
**And** the Contract Manager of C shows B as ended with endReason PARTICIPANT_OFFBOARDED

**AC8** (main)
Traces to: OB-R17, AD-19, AD-26
# GIVEN participant P is Offboarded and runs two agents, agent-a.example and agent-b.example, and participant C is Active and runs the connector release that includes this enabler\
**When** each of the two connectors of P sends a contract request to the connector of C\
**Then** the connector of C answers 403 in the DSP error to both

**AC9** (main)
Traces to: OB-R07, OB-R17, AD-26
# GIVEN participant P is Offboarding because its last attempt ended INTERRUPTED, and participant C is Active and runs the connector release that includes this enabler\
**When** the connector of P sends a contract request to the connector of C\
**Then** the connector of C answers 403 in the DSP error

**AC10** (main)
Traces to: OB-R17, AD-26
# GIVEN participant D is Active, and participant C is Active and runs the connector release that includes this enabler\
**When** the connector of D sends a catalogue request and then a contract request to the connector of C\
**Then** the catalogue request gets 200 with the offerings of C\
**And** the negotiation starts as before this enabler

**AC11** (corner)
Traces to: OB-R17, AD-26 (demo finding of 5 Dec 2026)
# GIVEN participant C is Active and runs the connector release that includes this enabler, and the attribute source returns an empty identity-attribute set for counterparty X\
**When** the connector of X sends a contract request to the connector of C\
**Then** the connector of C answers 403 in the DSP error\
**And** a catalogue request of an Active participant to C right after it still gets 200

**AC12** (corner)
Traces to: OB-R17, AD-26 (b)
# GIVEN participant C is Active and runs the connector release that includes this enabler, and the test stack makes the attribute source unreachable from C\
**When** the connector of an Offboarded participant P sends a contract request to the connector of C\
**Then** the connector of C answers 403 in the DSP error within its request time limit\
**And** no negotiation of C is left in state REQUESTED

**AC13** (corner)
Traces to: OB-R17, AD-26 (b)
# GIVEN participant C is Active and runs the connector release that includes this enabler, C's cache holds P as a member from a request at time T0, and P becomes Offboarded at time T1\
**When** the connector of P sends a contract request to the connector of C at T1 plus the attribute cache time of the test configuration\
**Then** the connector of C answers 403 in the DSP error
