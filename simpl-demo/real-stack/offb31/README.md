# OFFB-31 in the connector (demo build)

The off-boarding specification (simpl-offboarding, OB-R17, ADR-001, AD-26, story OFFB-31) asks every connector to refuse a counterparty that is not Active. This folder holds that change for the demo, made in Simpl-Open's own connector code:

- `src/`: three classes of connector-be v1.1.3 (`eu.europa.ec.simpl.iam.service`): `MembershipGuard` (new), `SimplIdentityService` and `IamExtension` (changed). `connector-be-v1.1.3.diff` shows the change against the tag.
- `build.sh`: builds `simpl-demo/connector-be:1.1.3-offb31` from the published image, compiling against the libraries inside it.
- `Dockerfile`: the published image with the patched jar.

What it does:

- **Incoming:** `verifyJwtToken` reads the sender's participant id from the token, asks the status, and fails verification when it is not ACTIVE. EDC then refuses the DSP message.
- **Outgoing:** `obtainClientCredentials` maps the counterparty's protocol address to a participant id and refuses to make a token when that participant is not ACTIVE, so nothing is sent.
- **Status read:** a url template (`simpl.membership.status.url`, `{id}` replaced), standing in for I9 getParticipantStatus. Only ACTIVE answers are cached (`simpl.membership.cache.seconds`, 300 by default, 10 in the demo so the video stays short). Time limit `simpl.membership.timeout.millis` (2000). A status that cannot be read is a refusal.
- **Address map:** `simpl.membership.address.map` (`address=participantId,...`), standing in for the agent addresses the Identity Provider records (AD-19). An address not in the map is not checked on the way out; the receiver still checks.
- **Start-time check:** a transfer or negotiation started through the management API toward a counterparty that is not Active is refused at once with 400 (a validation violation naming the reason), so nothing is created and nothing waits. EDC 0.10 keeps one validator per request type, so `IamExtension.start()` wraps the existing TransferRequest and ContractRequest validators (read by reflection, a demo shortcut) and still runs them for active counterparties.
- **Empty attributes:** a token without identity attributes now gives an empty list, not a null claim. That was the NullPointerException of the first demo.
- **Off by default:** without `simpl.membership.status.url` the connector behaves as before. The demo's story scripts switch it on after onboarding.

Deviations from the specification, found while building:

- The refusal code: the spec assumes `403` in the DSP error (O11). EDC answers a failed token verification itself, with its own code, not 403. What the demo shows is the caller's side: the management API (or the connector adapter in front of it) answers HTTP 502. To be settled with the connector owners under O11.
- A refused send is retried: when the connector refuses to make the token, EDC treats it as a send failure and retries 7 times (about two minutes) before the transfer ends TERMINATED. Fixed with a start-time check (below), so a new transfer or negotiation is refused before it exists.
- Outgoing checks need an address to participant mapping; the spec relies on AD-19 for that. Here it is configuration.

This is not a Simpl-Open release. Written by Claude (Opus) in the session of 5 Dec 2026 from the OFFB-31 criteria, not by the factory pipeline.

Observed in the recording of 5 Dec 2026 (act 4, after COMPLETED): consumer to provider catalogue request HTTP 502 with 0 datasets (refused before sending); a new negotiation refused (HTTP 502 from the adapter); a transfer on the old agreement refused at once with 400 (first recording: left in REQUESTING, ended only after 7 retries); provider to consumer catalogue request HTTP 502 (refused on arrival); no NullPointerException. Act 2 ran with the check on, so the Active path works. All 12 criteria were then run with `test_offb31.py`: 12 of 12 pass, see TEST-RESULT.md (AC6 with a DSP message sent directly, because the demo's provider connector cannot start a transfer as a consumer). Refusal codes seen: 400 at start, 502 at the caller's management API, 404 from the receiving connector on a refused transfer request.
