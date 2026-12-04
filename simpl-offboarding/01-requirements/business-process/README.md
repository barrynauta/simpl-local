# BP-OB: Off-boarding of a data space Participant

Status: **draft for approval** (4 Dec 2026), step 1 of the simpl-offboarding experiment. A new business process: it has no canonical source yet. The id BP-OB is provisional, until the business process owner assigns one.

The model is in ArchiMate: [bp-ob-offboarding.xml](./bp-ob-offboarding.xml) (Open Group exchange format; in Archi: File > Import > Open Exchange XML Model). The figures below are drawn from the same model by [views.py](./views.py). Requirements: [REQUIREMENTS.md](../REQUIREMENTS.md).

## Overview

This business process covers the off-boarding of a _Participant_ from a data space: the _Participant_ is removed for good, without leaving the data space inconsistent.

It includes the following main steps:

- **Select participant & confirm off-boarding**: the _Governance Authority_ selects the _Participant_ and confirms the off-boarding.
- **Verify no active contracts**: the _Governance Authority_ verifies that the _Participant_ is no longer party to any active contract.
- **Verify no active resource descriptions**: for a provider, the _Governance Authority_ verifies that no resource descriptions of the _Participant_ are still published.
- **Revoke credentials & close the participant**: the _Governance Authority_ revokes all credentials of the _Participant_ and closes it for good.
- **Notify participant of off-boarding**: the _Participant_ is told that it has been off-boarded.

## Actors

- _Governance Authority_
- _Participant_

## Assumptions

- The _Governance Authority_ has decided to off-board the _Participant_. Who asked for it, and why, is outside this process.
- The _Governance Authority_ has a role that may revoke credentials (SA03), and that role is assigned to the representative who off-boards.
- The _Participant_ has a registered contact address.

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

The _Governance Authority_ representative selects the _Participant_ in the participant list and confirms the off-boarding.

### BP-OB.02 Verify no active contracts

The _Governance Authority_ verifies that the _Participant_ is not party to any active contract: no running contract and no negotiation still in progress. The _Governance Authority_ performs this verification itself; it does not rely on the _Participant_'s statement. If the verification fails, or cannot be performed, the process continues with BP-OB.04.

### BP-OB.03 Verify no active resource descriptions

If the _Participant_ is a provider, the _Governance Authority_ verifies that none of its resource descriptions is still published. A _Participant_ that is only a consumer passes this step. If the verification fails, or cannot be performed, the process continues with BP-OB.04.

### BP-OB.04 Report failed checks

The off-boarding stops and nothing changes. The _Governance Authority_ representative sees which verification failed. The _Participant_ can prepare its exit further, after which the _Governance Authority_ can try again.

### BP-OB.05 Revoke credentials & close the participant

The _Governance Authority_ revokes all credentials of the _Participant_ and closes it: from the start of this step no new credentials are issued to the _Participant_, and at its end the _Participant_ is off-boarded. The step can be repeated safely until it is complete. An off-boarded _Participant_ cannot act in the data space, cannot obtain new credentials, cannot publish resource descriptions it still holds as drafts, and cannot be reactivated. To return, it must be onboarded again (BP03A).

### BP-OB.06 Notify participant of off-boarding

The _Governance Authority_ informs the _Participant_, at its registered contact address, that it has been off-boarded from the data space.

### BP-OB.07 Receive off-boarding notice

The _Participant_ receives the notice.

Every attempt, successful or stopped, is recorded by the _Governance Authority_: who, when, which _Participant_, the result and, when stopped, the failed verifications.

## Outcomes

- **Participant offboarded**: the _Participant_ is off-boarded for good; it stays visible in the participant list with that status.
- **Off-boarding stopped, nothing changed**: a verification failed or could not be performed.

## Requirements covered

| Step | Requirements |
|---|---|
| BP-OB.01 | OB-R01, OB-R11 |
| BP-OB.02 | OB-R02, OB-R08, OB-R09 |
| BP-OB.03 | OB-R03, OB-R09, OB-R14 |
| BP-OB.04 | OB-R04, OB-R08 |
| BP-OB.05 | OB-R05, OB-R06, OB-R07, OB-R10 |
| BP-OB.06, BP-OB.07 | OB-R12 |
| All steps | OB-R13 (every attempt recorded) |
| Outcome | OB-R15 |
