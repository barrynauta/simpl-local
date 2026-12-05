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

Acceptance criteria: to be written in step 4.
