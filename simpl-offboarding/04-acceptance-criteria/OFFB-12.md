# OFFB-12: [API] Offboarded participant is told by e-mail
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** to send the participant an e-mail once it is Offboarded,  
**so that** the participant learns that it has been off-boarded from the data space.

Traces to: OB-R12, BP-OB.06, BP-OB.07, AD-13, I3, I12, offboardParticipant, getOffboarding, getParticipant

### How

After the participant is set to Offboarded, write an EmailNotification for its registered contact address (applicantEmail in the Identity Provider) to my outbox in the same transaction as the attempt record, relay it to the Kafka topic notifications for the Notification Service, retry it when sending fails without undoing the off-boarding, show its state (QUEUED, SENT) on the attempt, and describe the message in an AsyncAPI file.

### Notes

- The text of the e-mail is step 5. Deploying the Notification Service on the governance authority agent (A14) is not a story but an enabler task for the deployment team (S3).
- *Step 4, C12, C13:* a participant without applicantEmail is still offboarded; no EmailNotification is written and the attempt shows notification NO_ADDRESS. The relay publishes at least once, so after a crash of the relay the e-mail may arrive twice; the message carries the attempt id so a duplicate can be traced.
- *Step 5, U6, U11, U16:* the Offboarding service renders the subject and the plain-text body of the EmailNotification itself, in English, from the step 5 texts (offb.email.* in 05-ux-ui/texts.json). It gets two new configuration values, the data space name and the governance authority's contact address, and reads the governance authority's name from the participant with isAuthority true. The date of the off-boarding is written out in English (for example "4 December 2026"), in the time zone of the governance authority agent.
- *Validation, decision 6:* the message is the plain published EmailNotification: channel email, to the applicantEmail, subject and message rendered, no cc; the attempt id is in the body. The AsyncAPI file is 02-architecture/asyncapi/offboarding-v1.yaml; the deviation from API-65 (no CloudEvents envelope) is recorded in AD-13. A FORCED attempt sends the same e-mail as a COMPLETED one.
- *Validation round 2, m10, m24, m25, m35:* the governance authority's name is a configuration value of the Offboarding service, like the data space name and the contact address, so no call has to find the participant with isAuthority true (refines U6). Every placeholder is cleaned before rendering: control characters are removed and the value is cut to 255 characters (OWASP-04). SENT means the message was handed to Kafka; delivery to the mailbox is not visible to the Offboarding service. Once SENT, the recipient and body are deleted from the outbox entry. The organisation and participant id come from the participant read (getParticipant, I3).
- *Factory run 1, C30, 5 Dec 2026:* the notification state in the 201 answer is the state when the answer is built, so QUEUED and SENT are both right (S4). The e-mail body is plain text with the paragraphs of the E1 text separated by one blank line and no fixed wrapping; criteria check the words and their order, not the line breaks.

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R12, BP-OB.06, BP-OB.07, AD-13, A13, I12, C13  
**Given** participant P with applicantEmail legal@acme.example has been offboarded with result COMPLETED  
**When** the outbox relay of the Offboarding service runs without a crash  
**Then** exactly one EmailNotification addressed to legal@acme.example, carrying the id of the attempt, is published on the Kafka topic notifications  
**And** the Notification Service sends it

**AC2 (main)**  
Traces to: OB-R12, AD-13, S4, offboardParticipant, getOffboarding, C30  
**Given** the off-boarding of participant P has answered 201 with result COMPLETED and notification QUEUED or SENT, the state when the answer was built (C30)  
**When** the EmailNotification has been handed to the topic notifications and I read the attempt again  
**Then** notification is SENT

**AC3 (main)**  
Traces to: OB-R12, BP-OB.06, AD-13, C12  
**Given** an off-boarding attempt for participant P ends with result STOPPED or INTERRUPTED, or ends with result COMPLETED while P has no applicantEmail  
**When** I read the attempt  
**Then** notification is NOT_APPLICABLE, or NO_ADDRESS for the completed attempt without an address  
**And** no EmailNotification for P is written  
**And** a completed attempt stays COMPLETED and P stays OFFBOARDED

**AC4 (main)**  
Traces to: OB-R12, AD-13, A14, m30  
**Given** Kafka is unavailable when participant P is offboarded  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P and every check passes  
**Then** I receive result COMPLETED and P is OFFBOARDED  
**And** notification stays QUEUED while Kafka is unavailable  
**And** once Kafka is available again the EmailNotification is published and notification becomes SENT within 30 seconds

**AC5 (corner)**  
Traces to: OB-R12, AD-04, AD-13  
**Given** attempt A1 for participant P ended INTERRUPTED and the repeated attempt A2 ends COMPLETED  
**When** the outbox relay has run  
**Then** exactly one EmailNotification for P exists, from A2

**AC6 (main)**  
Traces to: AD-13, ARCH-27, C13  
**Given** the attempt record and the outbox entry of a COMPLETED attempt have been written  
**And** the Offboarding service restarts before the relay has published the message, or after it published the message but before it marked the entry  
**When** the Offboarding service is running again  
**Then** the EmailNotification is published, in the second case possibly a second time  
**And** every copy carries the same attempt id

**AC7 (corner)**  
Traces to: OB-R15, AD-13  
**Given** participant P is OFFBOARDED  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P again and receive 409 invalidState  
**Then** no new EmailNotification for P is written

**AC8 (corner)**  
Traces to: AD-13, A23, API-62, decision 6, m30  
**Given** the AsyncAPI file of the Offboarding service, 02-architecture/asyncapi/offboarding-v1.yaml, checked in the build gate (a check of the artefact, not of behaviour)  
**When** it is validated  
**Then** it is a valid AsyncAPI 3.0 document that lists the channel notifications with the message EmailNotification and no other channel  
**And** EmailNotification has exactly the published members channel, message, to, cc and subject  
**And** its description records the deviation from API-65, as AD-13 does

**AC9 (main)**  
Traces to: OB-R12, AD-13, I12, C13, U6, decision 6, C30  
**Given** participant P with applicantEmail legal@acme.example has been offboarded with result COMPLETED in attempt A  
**When** the outbox relay publishes the EmailNotification for P  
**Then** the message is the plain published EmailNotification, without a CloudEvents envelope  
**And** channel is email, to is legal@acme.example, cc is not set, and subject is offb.email.subject rendered for P  
**And** message is the rendered body, whose last paragraph is the reference line with the id of A  
**And** message is plain text with the paragraphs of the E1 text separated by one blank line and no fixed wrapping; the words and their order are checked, not the line breaks (C30)

**AC10 (main)**  
Traces to: OB-R12, AD-13, I12, U6, U11, U16, m10, m31  
**Given** the Offboarding service is configured with data space name "Example Health Data Space", governance authority name "Example Governance Authority", contact address support@ga.example and the time zone Europe/Brussels  
**And** participant P (organization ACME Corp, applicantEmail legal@acme.example) has been offboarded in attempt A with finishedAt 2026-12-04T23:30:00Z  
**When** the outbox relay publishes the EmailNotification for P  
**Then** subject and message are offb.email.subject and offb.email.body.* of the step 5 texts, rendered with these values, with no placeholder left unfilled  
**And** the body names the date as "5 December 2026", in the time zone of the governance authority agent, not "4 December 2026"

**AC11 (corner)**  
Traces to: AD-13, U6, m10, m31  
**Given** the data space name, the governance authority name or the contact address is not configured  
**When** the Offboarding service starts  
**Then** it refuses to start and logs which configuration value is missing

**AC12 (corner)**  
Traces to: AD-13, OWASP-04, m25  
**Given** participant P has the organization "ACME Corp\r\nBcc: x@evil.example", or one longer than 255 characters, and is offboarded  
**When** the outbox relay publishes the EmailNotification for P  
**Then** subject and message hold no carriage return or line feed taken from the organization, and the organization appears cut to 255 characters
