# BP-OB Dynamic view

Status: **approved** (4 Dec 2026), step 2 of the simpl-offboarding experiment.

> **See also: [Business process](../../01-requirements/business-process/README.md)**: narrative description of BP-OB with its overview and detailed views (step 1).

How BP-OB runs at runtime: each business process step is linked to the application components, processes, functions and data objects that carry it out, in the style of the BP03A dynamic views. The model is in ArchiMate: [bp-ob-architecture.xml](./bp-ob-architecture.xml) holds the step 1 business process views and these four dynamic views in one model (Open Group exchange format; in Archi: File > Import > Open Exchange XML Model). The figures are drawn from the same model by [dynamic_views.py](./dynamic_views.py), which takes the business elements from step 1 so both steps use the same ids. The architecture itself, with its decisions and open questions, is in [ARCHITECTURE.md](../ARCHITECTURE.md) and [QUESTIONS.md](../QUESTIONS.md).

---

## Trace

**Step 1: select participant & confirm off-boarding (BP-OB.01)**

The Governance Authority Representative (role IATTR_M) selects the participant in the participant list of the Identity Provider Frontend and confirms the off-boarding. The frontend calls the Offboarding Service of the new Offboarding component, which checks the caller's role, takes a lock on the participant so that only one attempt runs at a time, and reads the participant from the Identity Provider, including the agents of the participant with their Tier 2 FQDN, which the Identity Provider records when it issues a credential (AD-19). The result of the attempt is shown back in the frontend.

![BP-OB dynamic view 1](./media/bp-ob-dv-1.png)
*Figure: the operator starts the off-boarding of a participant.*

**Step 2: verify & report (BP-OB.02 to BP-OB.04)**

The Offboarding Service runs the checks. It asks the Contract Manager on each agent of the participant whose latest credential is valid or suspended (C4), over Tier 2 mutual TLS, how many contracts are still active; the Contract Manager counts its agreements not in a final state and asks its own EDC Connector for negotiations still in progress. For a provider, it also asks the Catalogue how many of the participant's resource descriptions are still published; the agents and the Catalogue are called in parallel (C6). If a check fails, or cannot be performed (any answer other than a valid one, C5), the Offboarding Service records the attempt and answers with the stopped result, naming the failed checks.

> Note: the Governance Authority reaches each agent at the Tier 2 FQDN that the Identity Provider recorded when it issued the agent's credential (AD-19, question A2, approved 4 Dec 2026). Today no Governance Authority component stores these addresses; recording them is a change to the Identity Provider.

![BP-OB dynamic view 2](./media/bp-ob-dv-2.png)
*Figure: the checks on contracts and resource descriptions, and the report when a check fails.*

**Step 3: revoke credentials & close the participant (BP-OB.05)**

When all checks pass, the Offboarding Service sets the participant's status to OFFBOARDING in the Identity Provider, from which moment the Identity Provider refuses any new credential. It then revokes every credential of the participant through the Identity Provider's existing revoke operation (EJBCA revokes the certificate) and disables the participant's Tier 1 accounts on the Governance Authority agent through Users and Roles (A8), sets the status to OFFBOARDED, records the attempt and queues the notification. The Catalogue refuses to publish or approve a resource description whose issuer is not active, which closes the path for drafts.

![BP-OB dynamic view 3](./media/bp-ob-dv-3.png)
*Figure: the participant is marked, its credentials are revoked and it is closed.*

**Step 4: notify participant (BP-OB.06, BP-OB.07)**

The Offboarding Service relays the queued message to the existing Notification Service (Kafka topic `notifications`), which sends the e-mail to the participant's registered contact address. A participant without a registered contact address is still offboarded; no message is queued and the attempt shows that there was no address (C12).

![BP-OB dynamic view 4](./media/bp-ob-dv-4.png)
*Figure: the participant is told that it has been off-boarded.*
