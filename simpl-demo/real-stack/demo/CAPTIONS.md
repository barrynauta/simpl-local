# Captions per scene (demo.mp4)

Burnt in by `record.py` (overlay HTML in the page). Cards show real output read from the running stacks; ids change on every run.

## Title card (about 10 s)
- One participant's life in a data space
- Join, publish, share, leave. Through the real user interfaces.
- The Onboarding and Off-boarding components were generated from specifications by an AI spec factory.
- The rest is the published Simpl-Open R4.1 stack, with IAA, monitoring and logging switched off.

## Act 1 Onboarding (Onboarding UI, about 65 s)
- Act 1. A company wants to join the data space as a provider. It uses the Onboarding UI.
- The applicant starts a new onboarding request. (only when the applicant already has requests)
- Organisation, contact e-mail, and the type of participant.
- The request exists. The template asks for one document: the company statute.
- The applicant uploads the statute as a PDF.
- Then submits the request for review.
- Status after submit. The document is checked by the automatic rules first.
- Now the notary of the data space opens the list of requests.
- The notary reads the request and the uploaded statute.
- The template already carries the identity attributes: this participant may provide and consume.
- And approves.
- Approved. From now on this organisation has an identity: the participant id <id>.

## Act 2 Catalogue and contract (about 75 s)
- Card (terminal): the provider publishes its offering (SD tooling has no UI in R4.1, so this is a terminal card with the real answers). Caption: Act 2. The provider publishes an offering. The identity is the participant id from act 1.
- Now the consumer opens the catalogue UI of Simpl-Open and searches.
- The offering of the new provider is found.
- Details: price, policies, and the EDC connector of the provider that holds the data.
- Get Data starts a real contract negotiation between the two connectors.
- Step 1, contract negotiation. The consumer connector asks, the provider connector answers.
- Negotiation finished: the agreement is signed by both connectors.
- Step 2, transfer details. The consumer says where the data should go.
- Step 3, transfer. The data transfer is completed.
- Card (terminal): what the two connectors hold now. Caption: The UI shows the result. The connectors agree: one agreement, one completed transfer.

## Act 3 Off-boarding (Off-boarding UI, about 85 s)
- Act 3. The provider asks to leave. The operator of the data space uses the Off-boarding UI.
- The list shows every participant and its status. The provider is Active.
- The operator gives a reason, as the form requires.
- Attempt 1 is STOPPED, on purpose: a participant with active contracts or published offerings cannot leave.
- Nothing has changed. The provider first has to wind down its business.
- The counts came from the real connector and the real catalogue, not from a fixture.
- Card: where the counts came from. Caption: The service answers from what its agents report. Here the agents report what the real stack holds.
- Card: the provider withdraws its offering. Caption: The provider revokes its offering. The catalogue no longer shows it.
- Card: ending the agreement, honest version. Caption: EDC 1.1.3 cannot end an agreement. So the end is recorded in a simulated contract ledger.
- Back in the Off-boarding UI. The operator tries again.
- Attempt 2 is COMPLETED. Credentials revoked, accounts disabled, e-mail to the participant queued.
- The participant is now Offboarded.

## Act 4 After off-boarding (cards, about 50 s)
- Card: Does the off-boarded provider still take part? No: every connector checks the participant status (OB-R17, ADR-001, OFFB-31). Caption: Act 4. After off-boarding, the connectors refuse to deal with the off-boarded provider.
- Card (terminal): the consumer asks the off-boarded provider: catalogue request refused, new negotiation refused (HTTP 502), transfer on the old agreement refused at once. Caption: The consumer's connector refuses to deal with the off-boarded provider, also on the old agreement.
- Card (terminal): the provider asks the consumer: refused; refusals counted in the log; no connector errors. Caption: The refusal works in both directions, without errors in the connector.
- Card: how it is built, and what is still open (O10, O11, running transfers). Caption: Act 4 result. Off-boarding reaches the connector. Open points are listed for the owners.

## Closing cards (about 23 s)
- What is real, what is simulated (table from the README).
- Where the code is.
