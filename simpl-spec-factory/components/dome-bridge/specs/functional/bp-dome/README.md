# BP-DOME: DOME Marketplace Bridge, process steps

Derived at the handover from section 5 of [REQUIREMENTS.md](../../requirements/REQUIREMENTS.md) (step 1). The table rows are written as headings so the step 12 parser reads them; the words are unchanged. Do not edit: change step 1 and copy again.

Happy path first, then the failure exits. The official step ids are given where the source has them.

### BP-DOME.01 Federation Manager enables DOME discovery for a declared DOME environment

Official step: BP02G.01. Actor: Federation Manager. Requirements: DOME-R01, DOME-R03, DOME-R04, DOME-R23. Failure exits: environment not declared; caller lacks the role; DOME search schema cannot be loaded (Q8)

### BP-DOME.02 Federation Manager updates or removes the discovery configuration

Official step: BP02G (maintenance, SR6). Actor: Federation Manager. Requirements: DOME-R02, DOME-R23. Failure exits: configuration changed since it was read

### BP-DOME.03 Consumer selects the DOME Marketplace as a search scope

Official step: BP06.01, 6.8. Actor: Consumer. Requirements: DOME-R05. Failure exits: DOME discovery not enabled: the scope is not offered

### BP-DOME.04 Governance Authority forwards the search to DOME

Official step: BP06.12, 6.9. Actor: Query Mapper Adapter, Bridge. Requirements: DOME-R06, DOME-R09, DOME-R22, DOME-R27. Failure exits: DOME unavailable or too slow: results degraded (DOME-R10); DOME returns an error (DOME-R11)

### BP-DOME.05 Governance Authority aggregates and returns the results

Official step: BP06.12, 6.10. Actor: Query Mapper Adapter. Requirements: DOME-R07, DOME-R08. Failure exits: DOME part degraded (DOME-R10)

### BP-DOME.06 Federation Manager requests onboarding of the data space into DOME, with the request prepared in Simpl-Open with the information DOME requires and sent through the channel DOME gives, or withdraws a pending request

Official step: BP02F.01. Actor: Federation Manager. Requirements: DOME-R12, DOME-R23. Failure exits: onboarding already requested or active; request not pending, so it cannot be withdrawn

### BP-DOME.07 DOME decides or asks for clarification; the Federation Manager answers a clarification with a correction prepared in Simpl-Open and enters the result; Simpl-Open records it

Official step: BP02F.01, BP02F.02. Actor: DOME, Federation Manager. Requirements: DOME-R13. Failure exits: DOME rejects: no publication possible

### BP-DOME.08 Federation Manager configures the publication connection; the DOME publication schema is loaded

Official step: BP02F.03. Actor: Federation Manager. Requirements: DOME-R14, DOME-R15. Failure exits: credentials refused by DOME; schema cannot be loaded

### BP-DOME.09 Federation Manager updates the onboarding profile

Official step: BP02F.04. Actor: Federation Manager. Requirements: DOME-R16. Failure exits: onboarding not connected; DOME refuses the change

### BP-DOME.10 Federation Manager deactivates the onboarding, and removes the DOME credential secret by hand if the Bridge may not delete it

Official step: BP02F.05. Actor: Federation Manager. Requirements: DOME-R17. Failure exits: offerings still published (Q3)

### BP-DOME.11 AI service published as a DOME offering

Official step: SA12.01. Actor: Governance Authority AI services, Bridge. Requirements: DOME-R18, DOME-R21. Failure exits: data space not onboarded; DOME refuses the offering (Q11)

### BP-DOME.12 Change or new version propagated; offering withdrawn

Official step: SA12.02. Actor: Governance Authority AI services, Bridge. Requirements: DOME-R19, DOME-R20. Failure exits: offering unknown in DOME; DOME unavailable (Q11)

## Onboarding states


| State | Moves |
|---|---|
| Requested | from none, Rejected, Withdrawn or Deactivated by a request (DOME-R12); to Approved, Rejected or Clarification requested when the Federation Manager enters the DOME result (DOME-R13); to Withdrawn when the Federation Manager withdraws the request (DOME-R12) |
| Clarification requested | to Approved or Rejected when the result is entered (DOME-R13); stays when DOME asks again and that is entered (DOME-R13); to Withdrawn when the Federation Manager withdraws the request (DOME-R12) |
| Approved | to Connected when the publication connection is configured (DOME-R14, DOME-R15); to Deactivating (DOME-R17) |
| Rejected | to Requested by a new request (DOME-R12) |
| Withdrawn | to Requested by a new request (DOME-R12) |
| Connected | stays Connected when the profile is updated after DOME confirms (DOME-R16) or the credentials are replaced (DOME-R14); to Deactivating (DOME-R17). Only Connected allows publication and a profile update |
| Deactivating | to Deactivated when every published offering is withdrawn (DOME-R17); back to Connected when a withdrawal fails (DOME-R17) |
| Deactivated | to Requested by a new request (DOME-R12); the credentials are removed (DOME-R14) |

Note: BP-DOME.06 to BP-DOME.10 were drafted from the D1.3.1 description of BP02F and checked against the published page on 21 Dec 2026 (Q5). The clarification loop of BP02F.02 is covered by DOME-R13 since Q13 and V1.
