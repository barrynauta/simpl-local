# OFFB-0: [Epic] Governance Authority off-boards a participant
- Status: Draft
- Type: Epic
- Created: 2026-12-07
- Source: the main story above OFFB-1 to OFFB-31, asked for by the approver on 7 Dec 2026

## Description

**As a** Governance Authority,  
**I want** to off-board a participant,  
**so that** it can no longer take part in the data space.

Traces to: OB-R01 to OB-R17, BP-OB.01 to BP-OB.09

## What "no longer take part" means

Each outcome is delivered by the stories named after it.

- The participant is marked Offboarded, and the participant list shows it (OFFB-13, OFFB-14, OFFB-20).
- Its credentials are revoked, and it cannot get new ones (OFFB-1, OFFB-9, OFFB-15).
- Its accounts are disabled, so its users cannot log in (OFFB-10, OFFB-28, OFFB-29).
- Connectors refuse it, so it makes no new contracts and exchanges no data (OFFB-31).
- The Catalogue refuses its resource descriptions (OFFB-22).
- It is told by e-mail (OFFB-12).
- Every attempt is on record: who, when, and why it stopped (OFFB-11).

## Before it happens

A participant that still has active contracts or published resource descriptions is not off-boarded. Under ADR-002 (proposed 7 Dec 2026) the Governance Authority checks this by hand for the first release; the automatic checks (OFFB-5 to OFFB-7) come back with option C. When a check cannot be done, two operators together can force the off-boarding (OFFB-25 to OFFB-27).

## Stories

Start and checks

- [OFFB-1](OFFB-1.md) Off-board a participant whose checks all pass
- [OFFB-2](OFFB-2.md) Only role IATTR_M may off-board
- [OFFB-3](OFFB-3.md) Refused for an unknown participant, an offboarded one or the authority itself
- [OFFB-4](OFFB-4.md) One attempt per participant at a time
- [OFFB-5](OFFB-5.md) Check every agent for active contracts
- [OFFB-6](OFFB-6.md) Check a provider for active resource descriptions
- [OFFB-7](OFFB-7.md) A check that cannot be done stops the off-boarding
- [OFFB-8](OFFB-8.md) Stop and report every failed check, change nothing

Revocation and record

- [OFFB-9](OFFB-9.md) Repeat an interrupted off-boarding until Offboarded
- [OFFB-10](OFFB-10.md) Disable the participant's accounts
- [OFFB-11](OFFB-11.md) Record every attempt
- [OFFB-12](OFFB-12.md) Tell the participant by e-mail

Participant status (Identity Provider)

- [OFFB-13](OFFB-13.md) The participant carries a life-cycle status
- [OFFB-14](OFFB-14.md) Change the participant status
- [OFFB-15](OFFB-15.md) No new credentials for a participant that is not Active
- [OFFB-16](OFFB-16.md) Record each agent with its Tier 2 address (deferred, ADR-002)
- [OFFB-17](OFFB-17.md) Fill in the agents of older participants (deferred, ADR-002)

Screens

- [OFFB-18](OFFB-18.md) Start an off-boarding from the participant list
- [OFFB-19](OFFB-19.md) See the result of an attempt
- [OFFB-20](OFFB-20.md) See and filter the status in the participant list

Forced off-boarding (four eyes)

- [OFFB-25](OFFB-25.md) Request a forced off-boarding
- [OFFB-26](OFFB-26.md) A second operator confirms it
- [OFFB-27](OFFB-27.md) Request and confirm it in the participant list

Changes to other components

- [OFFB-21](OFFB-21.md) Catalogue counts active resource descriptions (deferred, ADR-002)
- [OFFB-22](OFFB-22.md) Catalogue refuses offers of a participant that is not Active
- [OFFB-23](OFFB-23.md) Contract Manager counts active contracts (deferred, ADR-002)
- [OFFB-24](OFFB-24.md) Only the governance authority may ask for that count (deferred, ADR-002)
- [OFFB-28](OFFB-28.md) Onboarding records the accounts it creates
- [OFFB-29](OFFB-29.md) Users and Roles lets the Offboarding service disable accounts

Enablers

- [OFFB-30](OFFB-30.md) Every agent offers the active contract check (deferred, ADR-002)
- [OFFB-31](OFFB-31.md) Every connector refuses a participant that is not Active

## Note

The epic has no acceptance criteria: each outcome above is tested through the criteria of its stories (`04-acceptance-criteria/`). The factory does not read this file.
