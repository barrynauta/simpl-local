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

Acceptance criteria: to be written in step 4.
