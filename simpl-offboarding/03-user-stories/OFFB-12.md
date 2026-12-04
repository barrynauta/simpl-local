# OFFB-12: [API] Offboarded participant is told by e-mail
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

after the participant is set to Offboarded, write an EmailNotification for its registered contact address (applicantEmail in the Identity Provider) to my outbox in the same transaction as the attempt record, relay it to the Kafka topic notifications for the Notification Service, retry it when sending fails without undoing the off-boarding, show its state (QUEUED, SENT) on the attempt, and describe the message in an AsyncAPI file

**So that**

the participant learns that it has been off-boarded from the data space.

Note: The text of the e-mail is step 5. Deploying the Notification Service on the governance authority agent (A14) is not a story but an enabler task for the deployment team (S3).

Note (step 4, C12, C13): a participant without applicantEmail is still offboarded; no EmailNotification is written and the attempt shows notification NO_ADDRESS. The relay publishes at least once, so after a crash of the relay the e-mail may arrive twice; the message carries the attempt id so a duplicate can be traced.

Traces to: OB-R12, BP-OB.06, BP-OB.07, AD-13, I3, I12, offboardParticipant, getOffboarding

Acceptance criteria: to be written in step 4.
