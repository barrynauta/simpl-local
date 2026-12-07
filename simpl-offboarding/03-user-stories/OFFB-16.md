# OFFB-16: [API] Identity Provider records each agent of a participant with its Tier 2 FQDN
- Status: Deferred (ADR-002, proposed 7 Dec 2026)
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** the Identity Provider to record each agent of a participant, with its Tier 2 address, when it issues a credential,  
**so that** I know every agent of the participant and can ask each one about active contracts.

Traces to: OB-R02, OB-R08, BP-OB.02, AD-19, AD-25, I3, I7, getParticipant, updateParticipantCSR, storeCSRFromParticipant

### How

Have the Identity Provider record, when it issues a credential, the agent it is for with the Tier 2 FQDN taken from the subjectAltName (dNSName) of the CSR, refuse a CSR without one with 400, and return the agents with the participant (property agents)

### Notes

- The CSR operation updateParticipantCSR is now in the step 2 changes file with its 400 for a CSR without a dNSName (added after S6).
- *Step 4, C4, C16:* the CSR must carry exactly one dNSName that is a valid host name, else 400. There is one agent entry per Tier 2 FQDN, pointing to the latest credential; a renewal or a new credential for the same FQDN updates the entry instead of adding one.
- *Validation round 2, M4, M16, m9:* the dNSName rule of C16 is refined (V5 proposed): with one dNSName that one is recorded; with several, the one equal to the subject's common name (CN); no dNSName, or several with none equal to the CN, gives 400. The host name must be under an allowed suffix of the data space, not an IP literal and not localhost (400), and not recorded for another participant (409 resourceInUse, V4 proposed, OWASP-11). The same rules apply to the Tier 2 operations storeCSRFromParticipant and requestCredentialsRenewalForParticipant. Host names are compared without regard to case (C27 proposed).
- *ADR-002, proposed 7 Dec 2026:* deferred. Off-boarding moves into the participant life cycle of the Identity Provider and the Governance Authority does the pre-checks by hand, as requested in May 2026; this story comes back only with option C of ADR-002 (an event-fed read model). Its criteria are kept and retired by ADR-002.

Acceptance criteria: to be written in step 4.
