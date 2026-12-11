# Off-boarding requirements: history

How the requirements in [REQUIREMENTS.md](REQUIREMENTS.md) came about. This file records; it does not define anything. When it and REQUIREMENTS.md seem to differ, REQUIREMENTS.md holds.

## Timeline

- **4 Dec 2026, step 1:** requirements OB-R01 to OB-R15 approved by Barry Nauta, the approver for this experiment, with the answers to Q1 to Q10 below (Q4 and Q7 changed).
- **4 Dec 2026, validation of steps 1 to 5:** decision 3 added OB-R16 (forced off-boarding with four eyes); decision 4 restated the known limit of Q5 (valid credentials suspended right after the mark, now in OB-R07).
- **4 Dec 2026, validation round 2:** m28 (V1 in `02-architecture/QUESTIONS.md`): the confirmation includes a mandatory reason, kept in the record (now in OB-R01 and OB-R13). m36: onboarding again after off-boarding (see the assumed answer O7). m17: the known limit of a participant that does not answer. The business process: both verifications drawn in parallel (M19, m2, m3); no contact address (C12, now in OB-R12); a forced request lapses after 3 working days (F3, now in OB-R16).
- **5 Dec 2026:** O7 assumed for the IAA owners. OB-R17 proposed from the demo finding below, revised after review CE1 to CE16 and re-check CN1 to CN4; the approver accepted the recommendation; validation pending.
- **9 Dec 2026:** one place per kind of content. The rules that lived only in notes or in the business process README (the mandatory reason, the suspension right after the mark, both checks always run, no contact address, the 3 working days, the checks again on confirmation) were written into the requirements; the README keeps the flow only; the history moved here. No rule changed in content.

## Demo finding behind OB-R17 (5 Dec 2026)

In simpl-demo/real-stack act 4, with IAA bypassed, an Offboarded provider's connector still answered catalogue requests, and its own requests hung only because the other connector crashed on its empty identity. OB-R06 did not say who refuses the connector; OB-R17 makes that testable. Offboarding is included because from that mark every credential is already suspended (OB-R07). Transfers already running when the status changes are not covered (step 2, known limit).

## Step 1 check (AI): questions and the approver's answers

| # | Question | Proposed answer | Approver, 4 Dec 2026 | Now in |
|---|---|---|---|---|
| Q1 | Revocation and status change are two actions. What if one succeeds and the other fails? | The flow first marks the participant **Offboarding** (no new credentials from that moment), then revokes, then sets Offboarded. It can be repeated safely until it ends in Offboarded; Offboarding is never shown as a final state. | Yes | OB-R07 |
| Q2 | The participant's contract manager does not answer (offline, error). | The check counts as failed ("contract check not possible"); off-boarding stops. Fail closed. | Yes. Refined by validation decision 3: fail closed stays; OB-R16 adds a recorded forced off-boarding with four eyes as the way out. | OB-R08, OB-R16 |
| Q3 | Which contracts count as active? | Every contract not in a final state: signed and running, and also negotiations still in progress. Terminated, expired and rejected ones do not count. | Yes | OB-R09 |
| Q4 | Which resource descriptions count as active? | Published and not withdrawn. Drafts that were never published do not count. | Yes, provided drafts can no longer be activated after off-boarding (OB-R10) | OB-R09, OB-R10 |
| Q5 | A new contract or publication could appear between the check and the revocation. | Accepted as a small window in the minimum scope; the Offboarding mark of Q1 stops new credentials, and it is noted as a known limit. | Yes. Refined by validation decision 4: valid credentials are suspended right after the mark, so the window stays bounded when an off-boarding is interrupted. | OB-R07, Known limits |
| Q6 | Which role may off-board? | The same governance authority role that may revoke credentials today. Every other role gets "not allowed". | Yes | OB-R11 |
| Q7 | Is the participant told? | Not in the minimum scope. The decision is recorded (Q8); a notice can be added later. | Changed: the participant receives an e-mail | OB-R12 |
| Q8 | Is the off-boarding recorded? | Yes: one audit record per attempt, with who, when, which participant, the result and, if stopped, the failed checks. | Yes | OB-R13 |
| Q9 | A participant that is both provider and consumer. | Both checks apply. A consumer only gets the contract check. | Yes | OB-R14 |
| Q10 | What does the participant list show afterwards? | The participant stays in the list with status Offboarded; it is not deleted. Off-boarding it again is refused. | Yes | OB-R15 |
