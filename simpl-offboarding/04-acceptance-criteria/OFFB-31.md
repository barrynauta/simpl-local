# OFFB-31: [Enabler] Every connector refuses an Offboarded participant
- Status: Draft
- Type: Story
- Created: 2026-12-05
- Source: demo of 5 Dec 2026 (simpl-demo/real-stack, act 4); OB-R17, AD-26, ADR-001

## Description and acceptance criteria

**As**

a participant of the data space

**I want** to

have my connector refuse every new catalogue request, negotiation and transfer start from or to a participant that is Offboarded, including on agreements made before its off-boarding

**So that**

an Offboarded participant can neither obtain data nor keep offering it, and my connector never crashes or waits on such a request.

Note: the change sits in the Simpl policy extension of the EDC connector on every participant agent, and in the Contract Manager for the reason it shows. Like OFFB-30 it is roll-out work for every participant, so its criteria check the deployed connector. Where the extension reads the identity attributes and the status, and whether DSP traffic already passes the OCSP check, is open (O10).

Traces to: OB-R06, OB-R17, AD-26, ADR-001, O10

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R17, AD-26
# GIVEN participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler\
**When** the connector of P sends a catalogue request to the connector of C\
**Then** the connector of C refuses it with a protocol error (401 or 403 in the DSP error body)\
**And** no offering is returned

**AC2** (main)
Traces to: OB-R17, AD-26
# GIVEN participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler\
**When** the connector of P sends a contract request for an offering of C\
**Then** the connector of C refuses it with a protocol error\
**And** no negotiation of C is left in state REQUESTED

**AC3** (main)
Traces to: OB-R17, AD-26
# GIVEN participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler\
**When** C asks its own connector to start a negotiation with the connector of P\
**Then** the connector of C refuses before it sends anything, with an error that names the counterparty as not a member

**AC4** (main)
Traces to: OB-R17, AD-26, ADR-001 §6.2
# GIVEN participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler\
**When** a transfer is started at the connector of C on agreement A between P and C, made before the off-boarding\
**Then** the connector of C refuses the transfer start\
**And** the Contract Manager of C shows A as ended with reason PARTICIPANT_OFFBOARDED\
**And** the connector of C still lists A as FINALIZED (known limit, step 2 §9)

**AC5** (main)
Traces to: OB-R17, AD-26
# GIVEN participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler\
**When** participant D, Active, sends a catalogue request and a contract request to the connector of C\
**Then** both are handled as before this enabler (no regression for Active participants)

**AC6** (corner)
Traces to: OB-R17, AD-26
# GIVEN participant C is Active and runs the connector release that includes this enabler\
**When** the connector of C receives a contract request from a counterparty whose identity-attribute set is empty\
**Then** the request is refused with a protocol error\
**And** the connector of C stays healthy, with no null pointer error in its log

**AC7** (corner)
Traces to: AD-26, AD-09
# GIVEN participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler\
**When** the participant status of P cannot be read (the Identity Provider does not answer) and P's connector sends a contract request to C\
**Then** the connector of C refuses it (fail closed)

**AC8** (corner)
Traces to: AD-26
# GIVEN participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler\
**When** the participant status of P cannot be read and P's connector sends a catalogue request to C\
**Then** the connector of C answers from its cache only if the cache is younger than the proof lifetime, else refuses

**AC9** (corner)
Traces to: OB-R17
# GIVEN participant P is Offboarded, and participant C is Active and runs the connector release that includes this enabler\
**When** P became Offboarded at time T and its connector sends a contract request to C at T plus the proof lifetime\
**Then** the connector of C refuses it
