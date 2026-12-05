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

Acceptance criteria: to be written in step 4.
