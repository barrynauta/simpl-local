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

Acceptance criteria: to be written in step 4.
