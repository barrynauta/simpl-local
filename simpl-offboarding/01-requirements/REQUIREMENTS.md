# Off-boarding a participant: requirements (step 1)

Status: **approved** by Barry Nauta, 4 Dec 2026 (answers to Q1 to Q10 below; Q4 and Q7 changed). Approver for this experiment: Barry Nauta. Refined after the validation of steps 1 to 5 (decisions 3 and 4 of `validation/DECISIONS.md`, 4 Dec 2026): OB-R16 added (forced off-boarding with four eyes) and the known limit of Q5 restated; and after round 2 of the validation (m28, m36 notes below); earlier answers are not rewritten.
Scope: the agreed minimum. This is a new business process for Simpl-Open, written from scratch; it does not depend on any earlier proposal.

Business process views (ArchiMate, overview and detailed): [business-process/README.md](business-process/README.md).

## Purpose

A governance authority can remove a participant from its data space for good, without leaving the data space inconsistent: no running contracts with a party that no longer exists, no published offers nobody can deliver.

## Actors

- **Governance authority (GA) operator:** the person at the governance authority who manages participants.
- **Participant:** a member of the data space; a provider, a consumer, or both.
- **System:** Simpl-Open: the governance authority's participant management with its credential function, the catalogue, and each participant's contract manager.

## Requirements

| Id | Requirement |
|---|---|
| OB-R01 | The GA operator can off-board one participant, chosen by its participant id, from the participant list. The system asks for confirmation first. |
| OB-R02 | Before anything changes, the system checks that the participant has no active contracts. The governance authority performs this check; it does not rely on the participant's own statement. |
| OB-R03 | If the participant is a provider, the system also checks that it has no active resource descriptions published in the catalogue. |
| OB-R04 | If a check fails, the off-boarding stops and nothing changes. The GA operator sees which check failed. |
| OB-R05 | If all checks pass, the system revokes all credentials of the participant and sets its status to **Offboarded**, in one automated flow without manual steps in between. |
| OB-R06 | Offboarded is final. An offboarded participant cannot act in the data space, cannot request or receive new credentials, and cannot be reactivated. To return it must be onboarded again as a new participant. |
| OB-R07 | While the flow runs, the participant is marked **Offboarding**: from that moment no new credentials are issued. The flow can be repeated safely until it reaches Offboarded; Offboarding is never a final state (Q1). |
| OB-R08 | If a check cannot be performed (for example the participant's contract manager does not answer), it counts as failed: off-boarding stops (Q2). |
| OB-R09 | Active contracts are all contracts not in a final state: running contracts and negotiations still in progress; terminated, expired and rejected ones do not count (Q3). Active resource descriptions are those published and not withdrawn (Q4). |
| OB-R10 | Resource descriptions of an offboarded participant that were never published (drafts) can no longer be published or activated (Q4). |
| OB-R11 | Only the governance authority role that may revoke credentials may off-board; every other caller is refused (Q6). |
| OB-R12 | When off-boarding succeeds, the participant receives an e-mail at its registered contact address saying it has been offboarded from the data space (Q7). |
| OB-R13 | Every attempt is recorded: who, when, which participant, the result and, when stopped, the failed checks (Q8). |
| OB-R14 | A participant that is both provider and consumer gets both checks; a consumer gets only the contract check (Q9). |
| OB-R15 | After off-boarding the participant stays in the participant list with status Offboarded; it is not deleted. Off-boarding it again is refused (Q10). |
| OB-R16 | When an off-boarding stopped only because a check could not be performed (never when a check found something active), a GA operator may ask for a **forced off-boarding**, giving a reason; the reason is mandatory. A second GA operator, not the one who asked, must confirm it (four eyes). The off-boarding then goes on as in OB-R05 and is recorded as forced, with the reason and both operators. No new role (validation decision 3). |
| OB-R17 | Refines OB-R06 for data exchange. The connector of an Active participant refuses every new catalogue request, contract negotiation and transfer start with a participant that is Offboarding or Offboarded, in both directions, also on agreements made before the off-boarding. It answers with a defined refusal, never an error of its own or a request left waiting. It does so at the latest 5 minutes after the participant's status changed. *Proposed 5 Dec 2026 from the demo finding, revised after review CE1 to CE16 and re-check CN1 to CN4; the approver accepted the recommendation; validation pending.* |

Known limit (Q5): a contract or publication could still appear between the checks and the Offboarding mark. The window is short and bounded: the mark of OB-R07 stops new credentials, and all valid credentials of the participant are suspended right after it, in one step. An interrupted off-boarding therefore does not leave the participant able to act while it waits for the repeat. The window is accepted in the minimum scope (refined by validation decision 4).

Note (validation round 2, m28, V1 in `02-architecture/QUESTIONS.md`, accepted 4 Dec 2026): the confirmation of OB-R01 includes a mandatory reason or case reference given by the GA operator, and the record of OB-R13 keeps it. OB-R01 and OB-R13 themselves are not rewritten until the approver decides.

Note (validation round 2, m36; O7 assumed 5 Dec 2026, until then a known limit): an offboarded organisation can be onboarded again as a new participant (OB-R06). The Identity Provider's createParticipant no longer counts an Offboarded participant when it checks the organisation name (step 2 §9, OFFB-14). This is an assumed answer of the IAA owners, not their answer; it is to be checked with them before go-live.

Known limit (validation, m17): by OB-R08 a participant that does not answer can block its own off-boarding. OB-R16 is the recorded way out. A participant left in Offboarding because a system keeps failing has no other exit than repeating the off-boarding.

Note (demo of 5 Dec 2026, simpl-demo/real-stack act 4): with IAA bypassed, an Offboarded provider's connector still answered catalogue requests, and its own requests hung only because the other connector crashed on its empty identity. OB-R06 did not say who refuses the connector; OB-R17 makes that testable. Offboarding is included because from that mark every credential is already suspended (OB-R07, Q5). The off-boarded participant's own connector is not asked to refuse anything: nobody can enforce that. Transfers already running when the status changes are not covered (step 2, known limit).

## Out of scope

- Who asks for the off-boarding and why (the participant, the authority, a court): the process starts when the GA operator decides.
- Everything needed to make the checks pass: ending contracts (which needs both parties), withdrawing resource descriptions, de-provisioning infrastructure, keeping or deleting logs. The participant does these beforehand.
- Making checks configurable per data space, extension hooks, and clean-up after off-boarding.

## Step 1 check (AI): questions and the approver's answers

The AI check found these open points. The approver's answers are folded into OB-R07 to OB-R15 above.

| # | Question | Proposed answer | Approver, 4 Dec 2026 |
|---|---|---|---|
| Q1 | Revocation and status change are two actions. What if one succeeds and the other fails? | The flow first marks the participant **Offboarding** (no new credentials from that moment), then revokes, then sets Offboarded. It can be repeated safely until it ends in Offboarded; Offboarding is never shown as a final state. | Yes |
| Q2 | The participant's contract manager does not answer (offline, error). | The check counts as failed ("contract check not possible"); off-boarding stops. Fail closed. | Yes. Refined by validation decision 3: fail closed stays; OB-R16 adds a recorded forced off-boarding with four eyes as the way out. |
| Q3 | Which contracts count as active? | Every contract not in a final state: signed and running, and also negotiations still in progress. Terminated, expired and rejected ones do not count. | Yes |
| Q4 | Which resource descriptions count as active? | Published and not withdrawn. Drafts that were never published do not count. | Yes, provided drafts can no longer be activated after off-boarding (OB-R10) |
| Q5 | A new contract or publication could appear between the check and the revocation. | Accepted as a small window in the minimum scope; the Offboarding mark of Q1 stops new credentials, and it is noted as a known limit. | Yes. Refined by validation decision 4: valid credentials are suspended right after the mark, so the window stays bounded when an off-boarding is interrupted. |
| Q6 | Which role may off-board? | The same governance authority role that may revoke credentials today. Every other role gets "not allowed". | Yes |
| Q7 | Is the participant told? | Not in the minimum scope. The decision is recorded (Q8); a notice can be added later. | Changed: the participant receives an e-mail (OB-R12) |
| Q8 | Is the off-boarding recorded? | Yes: one audit record per attempt, with who, when, which participant, the result and, if stopped, the failed checks. | Yes |
| Q9 | A participant that is both provider and consumer. | Both checks apply. A consumer only gets the contract check. | Yes |
| Q10 | What does the participant list show afterwards? | The participant stays in the list with status Offboarded; it is not deleted. Off-boarding it again is refused. | Yes |
