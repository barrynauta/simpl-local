# Off-boarding a participant: requirements (step 1)

Status: **approved** by Barry Nauta, 4 Dec 2026; OB-R17 proposed, validation pending. This file is the only place for the requirements: the business process ([business-process/README.md](business-process/README.md)) describes the flow and points here, and how each rule came about is in [HISTORY.md](HISTORY.md).
Scope: the agreed minimum. This is a new business process for Simpl-Open, written from scratch; it does not depend on any earlier proposal.

## Purpose

A governance authority can remove a participant from its data space for good, without leaving the data space inconsistent: no running contracts with a party that no longer exists, no published offers nobody can deliver.

## Actors

- **Governance authority (GA) operator:** the person at the governance authority who manages participants. In the business process: _Governance Authority_ (representative).
- **Participant:** a member of the data space; a provider, a consumer, or both.
- **System:** Simpl-Open: the governance authority's participant management with its credential function, the catalogue, and each participant's contract manager.

## Requirements

| Id | Requirement |
|---|---|
| OB-R01 | The GA operator can off-board one participant, chosen by its participant id, from the participant list. The system asks for confirmation first, and the GA operator gives a reason or case reference with it; the reason is mandatory. |
| OB-R02 | Before anything changes, the system checks that the participant has no active contracts. The governance authority performs this check; it does not rely on the participant's own statement. |
| OB-R03 | If the participant is a provider, the system also checks that it has no active resource descriptions published in the catalogue. |
| OB-R04 | The checks always all run, side by side, also when one of them fails. If a check fails, the off-boarding stops and nothing changes. The GA operator sees every check that failed or could not be performed. |
| OB-R05 | If all checks pass, the system revokes all credentials of the participant and sets its status to **Offboarded**, in one automated flow without manual steps in between. |
| OB-R06 | Offboarded is final. An offboarded participant cannot act in the data space, cannot request or receive new credentials, and cannot be reactivated. To return it must be onboarded again as a new participant. |
| OB-R07 | While the flow runs, the participant is marked **Offboarding**: from that moment no new credentials are issued, and all its valid credentials are suspended right after the mark, in one step, so it cannot act while the flow runs. The flow can be repeated safely until it reaches Offboarded; Offboarding is never a final state. |
| OB-R08 | If a check cannot be performed (for example the participant's contract manager does not answer), it counts as failed: off-boarding stops. |
| OB-R09 | Active contracts are all contracts not in a final state: running contracts and negotiations still in progress; terminated, expired and rejected ones do not count. Active resource descriptions are those published and not withdrawn. |
| OB-R10 | Resource descriptions of an offboarded participant that were never published (drafts) can no longer be published or activated. |
| OB-R11 | Only the governance authority role that may revoke credentials may off-board; every other caller is refused. |
| OB-R12 | When off-boarding succeeds, the participant receives an e-mail at its registered contact address saying it has been offboarded from the data space. A participant without a registered contact address is off-boarded all the same; no e-mail is sent, and the GA operator is told to inform it another way. |
| OB-R13 | Every attempt is recorded: who, when, which participant, the reason, the result and, when stopped, the failed checks. |
| OB-R14 | A participant that is both provider and consumer gets both checks; a consumer gets only the contract check. |
| OB-R15 | After off-boarding the participant stays in the participant list with status Offboarded; it is not deleted. Off-boarding it again is refused. |
| OB-R16 | When an off-boarding stopped only because a check could not be performed (never when a check found something active), a GA operator may ask for a **forced off-boarding**, giving a reason; the reason is mandatory. A second GA operator, not the one who asked, must confirm it (four eyes) or may cancel it; a request not confirmed within 3 working days (Monday to Friday) lapses. On confirmation the checks run again: if one now finds something active, the off-boarding stops as in OB-R04. Otherwise it goes on as in OB-R05 and is recorded as forced, with the reason and both operators. No new role. |
| OB-R17 | Refines OB-R06 for data exchange. The connector of an Active participant refuses every new catalogue request, contract negotiation and transfer start with a participant that is Offboarding or Offboarded, in both directions, also on agreements made before the off-boarding. It answers with a defined refusal, never an error of its own or a request left waiting. It does so at the latest 5 minutes after the participant's status changed. The off-boarded participant's own connector is not asked to refuse anything. *Proposed 5 Dec 2026, validation pending.* |

## Known limits

- **Between the checks and the mark** a contract or publication could still appear. The window is short and bounded by OB-R07, and accepted in the minimum scope.
- **A participant that does not answer** can block its own off-boarding (OB-R08). OB-R16 is the recorded way out. A participant left in Offboarding because a system keeps failing has no other exit than repeating the off-boarding.
- **Transfers already running** when the status changes are not covered by OB-R17.

## Assumed answers, to check before go-live

- **Onboarding again (O7, IAA owners):** the Identity Provider no longer counts an Offboarded participant when it checks the organisation name of a new participant, so an offboarded organisation can be onboarded again (OB-R06). Assumed 5 Dec 2026, not yet the owners' answer.

## Out of scope

- Who asks for the off-boarding and why (the participant, the authority, a court): the process starts when the GA operator decides.
- Everything needed to make the checks pass: ending contracts (which needs both parties), withdrawing resource descriptions, de-provisioning infrastructure, keeping or deleting logs. The participant does these beforehand.
- Making checks configurable per data space, extension hooks, and clean-up after off-boarding.
