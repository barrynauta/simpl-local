# Phase 3 log: one participant story across Onboarding, the real stack and Off-boarding

Run it: `bash demo/clean-start.sh` (all three stacks from zero, about 3 minutes, ends with the phase 2 smoke), then `bash demo/run-story.sh`
(about 3 minutes) or `bash smoke/smoke.sh story` (phase 1 to 2b checks plus the story, 56 story checks). Output of the last run:
`demo/last-story.txt`, `demo/last-story.json`, `smoke/last-run-phase3.txt`. Ids change on every run.

Verified from a clean start on 5 Dec 2026: 56 checks, 0 failed, memory 7.6 GiB for the three projects (simpl-real 5.4, demo-onboarding 0.9, demo-offboarding 1.3).
Also verified: the story can be re-run on the same stacks (new organisations, new ids, 54 checks passed on the second run).

## Design choices

1. **Identity.** The approved Onboarding request's `participantId` (in this build equal to the request id, it is the Idempotency-Key sent to the Identity Provider stub)
   becomes `edc.participant.id` of the provider and consumer EDC, `EDC_CONNECTOR_PARTICIPANT_ID` of the provider adapter, the `assigner` of the offering policies
   and `simpl:providedBy` of the SD. Written to `real-stack/.env` by the story, read by docker-compose (`PROVIDER_ID`, `CONSUMER_ID`).
2. **Attributes.** EDC connector-be 1.1.3 `SimplIdentityService.obtainClientCredentials` runs on EVERY outgoing DSP message. With `mocked.agent.identity.attributes` empty it calls
   `GET <client.authenticationprovider.url>/participant/identityAttributes` (plain OkHttp, no auth) and expects a JSON array of `AgentIdentityAttribute`
   (id, code, name, description, assignableToRoles, enabled, creationTimestamp, updateTimestamp, ISO date-times). The result is put in the token as `identity_attributes`.
   `glue/registry.py` (service `registry`, port 38091) answers it. One base url per EDC (`/provider`, `/consumer`) because the call carries no caller identity.
3. **Registry sources, read live on every call.** Attributes: `GET /v1/onboardingRequests/{participantId}` on the Onboarding build as notary1 (request must be APPROVED, attributes are the
   ones the notary assigned). Status: the Identity Provider stub of the Off-boarding build, which the Off-boarding service itself moves with PUT status. Only ACTIVE gets attributes.
4. **Off-boarding neighbours.** The glue programs the stubs of the Off-boarding build for the real participant ids (WireMock admin API, priority 5): Identity Provider as a
   stateful scenario (ACTIVE, OFFBOARDING, OFFBOARDED), credentials, Onboarding users, Users and Roles, the Catalogue count and the agent contract summary
   (`{agreements, negotiations, countedAt}` on `agent-r.example` for the provider, `agent-q.example` for the consumer). The two counts are rewritten from the real stack right before each attempt:
   agreements = provider EDC agreements (providerId = the Onboarding id) minus the ledger, negotiations = non-final negotiations of this run, catalogue = ACTIVE SDs in the federated
   catalogue whose `providedBy` is the provider. The factory builds are unchanged.
5. **Ending the agreement (the decision).** EDC 1.1.3 cannot do it: `DELETE /v3/contractagreements/{id}` gives 405, there is no terminate operation, and deleting the agreed asset gives 409
   ("referenced by at least one contract agreement"). Choice: the provider withdraws the offering for real (revokes its SD in the federated catalogue, `POST /self-descriptions/{id}/revoke`,
   so the catalogue count goes to 0) and the agreements are recorded as ended in a simulated Contract Manager ledger inside the glue (a list in the story process). The EDC itself is not told,
   and its contract definitions and assets stay. This is the honest shape: Off-boarding asks the agents, the real agent (Contract Manager) is disabled in this stack. No time-bounded policy
   was used because the offering policy (`deletion eq after_use`) has no end date and the SD tooling generates it.
6. **Gated offering.** The SD tooling policies hold no identity attribute, so identity attributes would never matter in the EDC. The glue adds one offering straight in the provider EDC whose contract
   policy is `consumption eq CONSUMER` (the EDC `ConsumptionConstraintFunction`, evaluated against the counterparty's token). This is simulated; it only exists to show where attributes bite.

## Failures and fixes (in order met)

1. **Wrong helper shapes.** Preflight GET on an EDC POST-only endpoint (404), journal entries of WireMock have no `request` wrapper in `requests/find`, a lambda indexed a tuple. Tooling only.
2. **FC publish 500 "Connection refused: stubs" after recreating stubs.** I recreated the stubs container to give it the provider id; it got a new IP and the federated catalogue (netty
   WebClient) kept the old one in its DNS cache. Fix: stubs does not get an env var any more; `stubs.py` asks the registry for the provider id on every call (`/admin/stats`), so stubs is never
   recreated. Guide impact: recreating a service that others call by name needs a restart of the callers.
3. **Off-boarding check `NOT_POSSIBLE` instead of FAILED/PASSED.** The agent credential id is the fingerprint of the agents certificate, and `demo-offboarding_certs` is regenerated on every
   clean start (new test CA). I had hard-coded the id of an earlier run. Fix: read `GET :28481/test-fixtures/agent-credential-id` at the start. The Off-boarding service refuses an agent whose
   certificate does not match a credential id of the participant, as designed.
4. **Gated negotiation through contract-consumption: HTTP 500, then 400.** First 500 NullPointerException `assignerNode is null` in the adapter: the offer needs `odrl:assigner` (a policy
   without assigner crashes the adapter), fixed by giving the gated policy an assigner. Then 400: the adapter (edc-connector-adapter 1.19.2) rebuilds the ContractRequest with only
   the `@vocab` and `odrl` prefixes, so a policy that uses `edc:consumption` cannot be expanded and the EDC answers a bare 400 HTML. Workaround (stated fallback after the first attempts): gated
   offerings are negotiated directly at the EDC management API (with the `edc` prefix in the request context). Guide impact: a Simpl UI user cannot negotiate an offering whose policy
   uses any `edc:` constraint, and the 400 has no message.
5. **Self-negotiation needs `odrl:assigner` as an object** (`{"@id": ...}`), the catalogue gives a plain string for some offers.
6. **eIDAS-off backend, backend-short, agent-untrusted** started by a plain `compose up` of the factory builds. clean-start.sh now starts only the services the story needs (saves 0.7 GB).

No blocker needed more than three attempts.

## What is real and what is simulated

Real: Onboarding build (applicant, notary, approval, participant id, identity attributes), Off-boarding build (checks, state moves, credentials, notification), all Simpl-Open R4.1 components of the
real stack as in phase 2, EDC identity token built from the registry on every message, the DSP traffic, negotiations, transfers, the federated catalogue revoke.
Simulated: the Identity Provider, Security Attributes Provider, Users and Roles, Contract Manager agent and notification targets (stubs of the factory builds), the participant registry (our glue,
replaces the Tier 1 authentication provider), the Contract Manager ledger that ends agreements, the gated offering, and the unsigned VC and quality scoring stubs of phase 2. The agent
(WireMock) answers counts that the glue computes from the real EDC, so the counts are real, the answerer is not.

## Findings for the off-boarding design

F1. **EDC 1.1.3 cannot end a contract agreement** (405 on DELETE, no terminate, asset undeletable while an agreement exists). The Off-boarding check "active contracts" has no real
    source in R4.1 without the Contract Manager. The Contract Manager has to hold the termination state, the EDC will not.
F2. **Identity attributes only bite where a policy asks for them.** The SD-tooling policies (`deletion eq after_use`) contain none. Only the EDC `consumption` constraint reads the claim, and only
    in the negotiation scope, against the COUNTERPARTY's token. Revoking a participant's attributes does not stop others from negotiating with it.
F3. **Live revocation of rights (the open risk), observed after COMPLETED.**
    - Registry answers `[]` for the provider at once, no restart (EDCs ask on every message).
    - The off-boarded provider's EDC still serves incoming requests: the consumer's new DSP catalogue request got HTTP 200 and the offers (E1). The EDC does not consult any participant status.
    - But everything the off-boarded EDC SENDS now fails at the receiver: an empty list gives a token without `identity_attributes`, the receiving EDC throws a NullPointerException
      (`ParticipantAgent.<init>`, `Map.copyOf` with a null claim) and answers 500 (85 stack traces in the consumer EDC log in one run). Result:
      a new negotiation consumer to provider stays REQUESTED (provider side AGREEING, retrying), a NEW transfer on the OLD agreement stays REQUESTED (provider side STARTING),
      the provider's own catalogue request against itself gives 502 (E2, E4, E5, E6).
    - So existing agreements stop working after off-boarding, but only by an accident of null handling. It is no decision, it looks like an outage on the other party's side
      (500s at the consumer), it happens only when the registry answers an empty list (an attribute with another code would let everything through), the provider keeps accepting inbound
      requests and the retry loops stay open. The off-boarding design needs an explicit enforcement point (for example a policy check on the counterparty's status, or revocation of the
      identity token at the Tier 1 authentication provider) and a defined state for agreements that are cut off.
    - Before COMPLETED (status ACTIVE, also after STOPPED) all of it works, shown in act 2 (negotiation FINALIZED, transfer COMPLETED, gated offering FINALIZED for provider and consumer).
F4. **The two Off-boarding checks, wired to real state, behave as designed**: first attempt STOPPED with both checks FAILED (3 agreements, 1 published SD), second COMPLETED
    (credentials revoked, account disabled, notification QUEUED), a repeat answers 409 invalidState, status OFFBOARDED visible at the Identity Provider stub.
F5. **Adapter limitation**: policies with `edc:` prefix cannot be negotiated through contract-consumption (item 4 above), and a policy without assigner crashes the adapter.
F6. **DNS cache after recreate** (item 2 above) is a real operational trap for any redeploy of a shared dependency.

## Memory

Measured at the end of the story (docker stats): simpl-real 5.4 GiB (20 containers plus registry), demo-onboarding 0.9 GiB (7 containers), demo-offboarding 1.3 GiB (7 containers): 7.6 GiB.
The factory run stacks (ob-factory-run3, offb-factory-run1) and graphiti, which also run on this machine, are not counted.

## Estimate for phase 4 (captioned video through the UIs)

About one working day. Onboarding UI (24633) and catalogue UI (38100) exist; the Off-boarding UI does not run in the demo stack (the factory run has one on 4733, backend and stubs differ: it would
have to be started as part of demo-offboarding, about 1 hour, and the glue stubs repointed to its ports). Steps: Playwright script per act (login in Keycloak as applicant, notary, operator; the
catalogue UI has no login), captions by overlay, pauses for the EDC retries in act 3 (about 40 seconds each, trim or speed up). The registry and the stub programming are already scripted,
so the video script mostly calls `run-story.py` pieces; the risk is the Off-boarding UI against the demo stubs and the wait for the stuck negotiation. Plan one extra half day for retakes.
