# BP-OB: Off-boarding of a data space Participant

Status: **approved** (4 Dec 2026), a new business process with no canonical source yet; the id BP-OB is provisional until the business process owner assigns one. This page describes the flow only. **The rules are in [REQUIREMENTS.md](../REQUIREMENTS.md)**, and each step names the ones it carries out; how the process came about is in [HISTORY.md](../HISTORY.md).

The model is in ArchiMate: [bp-ob-offboarding.xml](./bp-ob-offboarding.xml) (Open Group exchange format; in Archi: File > Import > Open Exchange XML Model). The figures below are drawn from the same model by [views.py](./views.py). The model validates against the Open Group 3.1 exchange schema (`ARCHIMATE_XSD_DIR=<folder with archimate3_Diagram.xsd and xml.xsd> python3 views.py` runs xmllint offline), and every relationship, also those behind a nesting, is one the ArchiMate relationship table allows. Junctions are drawn over the process box but are not part of it.

## Overview

The _Governance Authority_ removes a _Participant_ from its data space for good (purpose and scope: [REQUIREMENTS.md](../REQUIREMENTS.md)). It selects the _Participant_, verifies that nothing is still active, and then revokes and closes, or stops and reports. A variant, the forced off-boarding, is the way out when a verification could not be performed. The _Participant_ is told at the end.

## Actors

- _Governance Authority_ (its representative is the GA operator of the requirements)
- _Participant_

## Assumptions and prerequisites

- What is out of scope, and what the _Participant_ must do beforehand: [REQUIREMENTS.md](../REQUIREMENTS.md), Out of scope.
- Processes that come before: the _Participant_ was onboarded (BP03A), ended its contracts (BP07) and withdrew its resource descriptions (BP05B).

![BP-OB figure 1](./media/bp-ob-figure-1.png)
*BP-OB figure 1: overview*

![BP-OB figure 2](./media/bp-ob-figure-2.png)
*BP-OB figure 2: detailed*

## Process steps

### Trigger: decision to off-board a participant

The _Governance Authority_ decides to off-board a _Participant_ of its data space.

### BP-OB.01 Select participant & confirm off-boarding

The representative selects the _Participant_ in the participant list and confirms, with a reason. Rules: OB-R01, OB-R11.

### BP-OB.02 Verify no active contracts

The _Governance Authority_ verifies the _Participant_'s contracts, together with BP-OB.03. Rules: OB-R02, OB-R04, OB-R08, OB-R09, OB-R14.

### BP-OB.03 Verify no active resource descriptions

For a provider, the _Governance Authority_ verifies its published resource descriptions, together with BP-OB.02. When both are done: all passed, go to BP-OB.05; otherwise go to BP-OB.04. Rules: OB-R03, OB-R04, OB-R09, OB-R14.

### BP-OB.04 Report failed checks

The off-boarding stops and the representative sees what failed. The _Participant_ can prepare further and the _Governance Authority_ can try again; if a verification could only not be performed, it can go to BP-OB.08 instead. Rules: OB-R04, OB-R08, OB-R16.

### BP-OB.05 Revoke credentials & close the participant

The _Governance Authority_ marks the _Participant_, revokes its credentials and closes it; the step can be repeated until it is complete. Rules: OB-R05, OB-R06, OB-R07, OB-R10.

### BP-OB.08 Request forced off-boarding (variant)

A representative asks for a forced off-boarding, with a reason. Nothing changes yet. Rule: OB-R16.

### BP-OB.09 Confirm forced off-boarding (variant, second representative)

A second representative confirms or cancels the request. On confirmation the verifications run again: something active, go to BP-OB.04; otherwise go to BP-OB.05. Rule: OB-R16.

### BP-OB.06 Notify participant of off-boarding

The _Governance Authority_ informs the _Participant_ that it has been off-boarded. Rule: OB-R12.

### BP-OB.07 Receive off-boarding notice

The _Participant_ receives the notice. Rule: OB-R12.

Every attempt, through every path, is recorded: OB-R13.

## Outcomes

- **Participant offboarded**, at the end of BP-OB.05, also when forced: OB-R06, OB-R15, OB-R16.
- **Off-boarding stopped, nothing changed**: OB-R04.
