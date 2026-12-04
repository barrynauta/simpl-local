# BP-OB: Off-boarding of a data space Participant

Status: **approved** (4 Dec 2026), step 1 of the simpl-offboarding experiment; forced off-boarding (BP-OB.08, BP-OB.09) and the suspension right after the mark added after the validation (decisions 3 and 4, 4 Dec 2026); the two verifications drawn in parallel and the model made schema valid in the second validation round (M19, m2, m3, 4 Dec 2026). A new business process: it has no canonical source yet. The id BP-OB is provisional, until the business process owner assigns one.

The model is in ArchiMate: [bp-ob-offboarding.xml](./bp-ob-offboarding.xml) (Open Group exchange format; in Archi: File > Import > Open Exchange XML Model). The figures below are drawn from the same model by [views.py](./views.py). The model validates against the Open Group 3.1 exchange schema (`ARCHIMATE_XSD_DIR=<folder with archimate3_Diagram.xsd and xml.xsd> python3 views.py` runs xmllint offline), and every relationship, also those behind a nesting, is one the ArchiMate relationship table allows. Junctions are drawn over the process box but are not part of it. Requirements: [REQUIREMENTS.md](../REQUIREMENTS.md).

## Overview

This business process covers the off-boarding of a _Participant_ from a data space: the _Participant_ is removed for good, without leaving the data space inconsistent.

It includes the following main steps:

- **Select participant & confirm off-boarding**: the _Governance Authority_ selects the _Participant_ and confirms the off-boarding.
- **Verify no active contracts**: the _Governance Authority_ verifies that the _Participant_ is no longer party to any active contract.
- **Verify no active resource descriptions**: for a provider, the _Governance Authority_ verifies that no resource descriptions of the _Participant_ are still published. Both verifications are always performed, side by side; if one or more fail, the _Governance Authority_ sees all of them at once.
- **Revoke credentials & close the participant**: the _Governance Authority_ revokes all credentials of the _Participant_ and closes it for good.
- **Notify participant of off-boarding**: the _Participant_ is told that it has been off-boarded.

A variant covers a _Participant_ whose verification could not be performed (for example its agent no longer answers): a _Governance Authority_ representative requests a **forced off-boarding** with a reason, and a second representative confirms it (four eyes) before the process goes on with revoking and closing.

## Actors

- _Governance Authority_
- _Participant_

## Assumptions

- The _Governance Authority_ has decided to off-board the _Participant_. Who asked for it, and why, is outside this process.
- The _Governance Authority_ has a role that may revoke credentials (SA03), and that role is assigned to the representative who off-boards.
- If the _Participant_ has no registered contact address, it is still off-boarded: the notice is not sent and the representative is told (C12).

## Prerequisites

- **Participant onboarded**: the _Participant_ was onboarded (BP03A).
- **Participant prepared its exit**: the _Participant_ has ended its contracts (BP07) and withdrawn its resource descriptions (BP05B) beforehand. This is done by the _Participant_ and is not part of this process; off-boarding only verifies it.

![BP-OB figure 1](./media/bp-ob-figure-1.png)
*BP-OB figure 1: overview*

![BP-OB figure 2](./media/bp-ob-figure-2.png)
*BP-OB figure 2: detailed*

## Process steps

### Trigger: decision to off-board a participant

The _Governance Authority_ decides to off-board a _Participant_ of its data space.

### BP-OB.01 Select participant & confirm off-boarding

The _Governance Authority_ representative selects the _Participant_ in the participant list and confirms the off-boarding, giving the reason for it; the reason is mandatory (m28, proposed in V1, awaiting the approver).

### BP-OB.02 Verify no active contracts

The _Governance Authority_ verifies that the _Participant_ is not party to any active contract: no running contract and no negotiation still in progress. The _Governance Authority_ performs this verification itself; it does not rely on the _Participant_'s statement. It runs together with BP-OB.03: both verifications are always performed, also when one of them fails. If one or more verifications fail, or cannot be performed, the process continues with BP-OB.04, which names all of them. Which verifications apply depends on what the _Participant_ is (provider, consumer or both, OB-R14).

### BP-OB.03 Verify no active resource descriptions

If the _Participant_ is a provider, the _Governance Authority_ verifies that none of its resource descriptions is still published. A _Participant_ that is only a consumer passes this step. It runs together with BP-OB.02. When both verifications are done: if all passed, the process continues with BP-OB.05; if one or more failed or could not be performed, it continues with BP-OB.04.

### BP-OB.04 Report failed checks

The off-boarding stops and nothing changes. The _Governance Authority_ representative sees every verification that failed or could not be performed. The _Participant_ can prepare its exit further, after which the _Governance Authority_ can try again. When the off-boarding stopped only because a verification could not be performed, the _Governance Authority_ can instead continue with BP-OB.08.

### BP-OB.05 Revoke credentials & close the participant

The _Governance Authority_ revokes all credentials of the _Participant_ and closes it: from the start of this step no new credentials are issued to the _Participant_, its valid credentials are suspended at once, so it cannot act while the step runs, and at its end the _Participant_ is off-boarded. The step can be repeated safely until it is complete. An off-boarded _Participant_ cannot act in the data space, cannot obtain new credentials, cannot publish resource descriptions it still holds as drafts, and cannot be reactivated. To return, it must be onboarded again (BP03A).

### BP-OB.08 Request forced off-boarding (variant)

Only when the off-boarding stopped because a verification could not be performed, and never when a verification found an active contract or a published resource description. The _Governance Authority_ representative asks for a forced off-boarding and gives the reason; the reason is mandatory. Nothing changes yet.

### BP-OB.09 Confirm forced off-boarding (variant, second representative)

A second _Governance Authority_ representative, not the one who asked, reads the request and its reason and confirms it (four eyes); or cancels it. A request that is not confirmed within 3 working days (Monday to Friday) lapses. On confirmation the verifications are performed again: if one now finds something active, the off-boarding stops as in BP-OB.04. Otherwise the process continues with BP-OB.05, and the attempt is recorded as forced, with the reason and both representatives.

### BP-OB.06 Notify participant of off-boarding

The _Governance Authority_ informs the _Participant_, at its registered contact address, that it has been off-boarded from the data space. A _Participant_ without a registered contact address gets no notice; it is off-boarded all the same, and the representative is told to inform it another way (C12).

### BP-OB.07 Receive off-boarding notice

The _Participant_ receives the notice.

Every attempt, successful or stopped, is recorded by the _Governance Authority_: who, when, which _Participant_, the result and, when stopped, the failed verifications.

## Outcomes

- **Participant offboarded**: reached at the end of BP-OB.05, not when the notice is received; the _Participant_ is off-boarded for good; it stays visible in the participant list with that status. This includes a forced off-boarding, which is recorded as forced.
- **Off-boarding stopped, nothing changed**: a verification failed or could not be performed.

## Requirements covered

| Step | Requirements |
|---|---|
| BP-OB.01 | OB-R01, OB-R11 |
| BP-OB.02 | OB-R02, OB-R08, OB-R09, OB-R14 |
| BP-OB.03 | OB-R03, OB-R09, OB-R14 |
| BP-OB.04 | OB-R04, OB-R08 |
| BP-OB.05 | OB-R05, OB-R06, OB-R07, OB-R10 |
| BP-OB.06, BP-OB.07 | OB-R12 |
| All steps | OB-R13 (every attempt recorded) |
| BP-OB.08, BP-OB.09 | OB-R16 (and OB-R08: the way out of a check that cannot be performed) |
| Outcome | OB-R15 |
