# BP-OB Dynamic view

Status: **approved** (4 Dec 2026), step 2 of the simpl-offboarding experiment; dynamic view 3 changed and dynamic view 5 added after the validation decisions 1 to 4 and 8 (4 Dec 2026); views 1 to 3 corrected and the model made schema valid in the second validation round (M19, m2, m3, 4 Dec 2026).

> **See also: [Business process](../../01-requirements/business-process/README.md)**: narrative description of BP-OB with its overview and detailed views (step 1).

How BP-OB runs at runtime: each business process step is linked to the application components, processes, functions and data objects that carry it out, in the style of the BP03A dynamic views. The model is in ArchiMate: [bp-ob-architecture.xml](./bp-ob-architecture.xml) holds the step 1 business process views and these five dynamic views in one model (Open Group exchange format; in Archi: File > Import > Open Exchange XML Model). The figures are drawn from the same model by [dynamic_views.py](./dynamic_views.py), which takes the business elements, relationships and notes from step 1 so both steps use the same ids (step 1 relationships `rel-n`, dynamic view relationships `dv-rel-n`). The model validates against the Open Group 3.1 exchange schema (`ARCHIMATE_XSD_DIR=<folder with archimate3_Diagram.xsd and xml.xsd>` makes the generator run xmllint offline). Every relationship is one the ArchiMate relationship table allows, and every nesting in a view is backed by one: a component is assigned to its processes and functions, a process or function realises the Offboarding Service, a process is composed of its functions, a grouping aggregates its content. Junctions are drawn over the boxes but are not part of them. Access relationships carry their type: read is drawn with the arrow toward the function, write toward the data object. The architecture itself, with its decisions and open questions, is in [ARCHITECTURE.md](../ARCHITECTURE.md) and [QUESTIONS.md](../QUESTIONS.md).

---

## Trace

**Step 1: select participant & confirm off-boarding (BP-OB.01)**

The Governance Authority Representative (role IATTR_M) starts the frontend's Off-board Participant process: it selects the participant in the participant list of the Identity Provider Frontend and confirms the off-boarding. The frontend calls the Offboarding Service of the new Offboarding component, which checks the caller's role, takes a lock on the participant so that only one attempt runs at a time, and reads the participant from the Identity Provider, including the agents of the participant with their Tier 2 FQDN, which the Identity Provider records when it issues a credential (AD-19). The answer of the Offboarding Service (the attempt, or an error) is shown back in the frontend.

![BP-OB dynamic view 1](./media/bp-ob-dv-1.png)
*Figure: the operator starts the off-boarding of a participant.*

**Step 2: verify & report (BP-OB.02 to BP-OB.04)**

The Offboarding Service reads the participant. If it is Active, it runs the checks; if it is already Offboarding, the attempt is a repeat and goes straight to closing the participant (step 3), without running the checks again (AD-04). Every applicable check starts at once and runs to its end, also when another one fails (AD-03, C6). It asks the Contract Manager on each agent of the participant whose latest credential is valid (C4; a suspended certificate is assumed not to pass mTLS, O1), over Tier 2 mutual TLS, how many contracts are still active; the Contract Manager counts its agreements not in a final state and asks for negotiations still in progress through the EDC Connector Adapter (reused; the query to be confirmed, O4), which is the only way it reaches its EDC Connector. For a provider, it also asks the Catalogue how many of the participant's resource descriptions are still published; the agents and the Catalogue are called in parallel (C6). When every check has an outcome: if all passed, the participant is closed (step 3); if one or more failed, or could not be performed (any answer other than a valid one, C5), the Offboarding Service records the attempt and answers with the stopped result, naming every failed check.

> Note: the Governance Authority reaches each agent at the Tier 2 FQDN that the Identity Provider recorded when it issued the agent's credential (AD-19, question A2, approved 4 Dec 2026). Today no Governance Authority component stores these addresses; recording them is a change to the Identity Provider.

![BP-OB dynamic view 2](./media/bp-ob-dv-2.png)
*Figure: the checks on contracts and resource descriptions, and the report when a check fails.*

**Step 3: revoke credentials & close the participant (BP-OB.05)**

When all checks pass, the Offboarding Service first writes a start entry for the attempt (operator, reason, check outcomes) and holds the outbox entry; if it cannot, the answer is 503 and nothing changes (AD-24). Then it sets the participant's status to OFFBOARDING in the Identity Provider, from which moment the Identity Provider refuses any new credential. Right after the mark it suspends every valid credential in one step (AD-23, validation decision 4). It then revokes every credential of the participant through the Identity Provider's existing operation (EJBCA revokes the certificate), trying each one also after a failure (decision 8). Only when every revocation succeeded does it read the Tier 1 user ids that Onboarding recorded for the participant and disable exactly those accounts through Users and Roles, with its own token and the scope `user:disable` (AD-21, decisions 1 and 2). Only when every account is disabled does it set the status to OFFBOARDED and then write the end entry (Completed) and release the outbox entry in one transaction; without a registered contact address no e-mail is sent (C12). A recovery job closes attempts left without an end entry once their lock has expired, from the participant status read back (AD-24). A failed revocation or account, and any other error after the Offboarding mark, ends the attempt Interrupted with exact counts; the participant stays Offboarding, so OFFBOARDED is never set before the accounts are disabled. The Catalogue reads the issuer's status from the Identity Provider through getParticipantStatus (I9, m23) and refuses publication (addSelfDescription, addResource) for an issuer that is not Active, which closes the path for drafts; it refuses approval as well only if the approval step of BP05B 5B.5.13 is built.

![BP-OB dynamic view 3](./media/bp-ob-dv-3.png)
*Figure: the participant is marked, its credentials are revoked and it is closed.*

**Step 4: notify participant (BP-OB.06, BP-OB.07)**

The Offboarding Service relays the outbox entry to the Notification Service, reused and newly deployed on the governance authority agent (A14), (Kafka topic `notifications`), which sends the e-mail to the participant's registered contact address. A participant without a registered contact address is still offboarded; no message is queued and the attempt shows that there was no address (C12).

![BP-OB dynamic view 4](./media/bp-ob-dv-4.png)
*Figure: the participant is told that it has been off-boarded.*

**Step 5: forced off-boarding with four eyes (BP-OB.08, BP-OB.09)**

Added after the validation (decision 3, AD-20). When an attempt stopped only because a check could not be performed, a Governance Authority Representative requests a forced off-boarding in the Identity Provider Frontend, with a mandatory reason. The Offboarding Service records the request as pending. Another representative with the same role reviews it and confirms it; the Offboarding Service refuses a confirmation by the requester, runs the checks again and, when none of them found something active, closes the participant as in step 3. The attempt is recorded with the result FORCED, the reason and both representatives.

![BP-OB dynamic view 5](./media/bp-ob-dv-5.png)
*Figure: a forced off-boarding is requested by one representative and confirmed by a second one.*
