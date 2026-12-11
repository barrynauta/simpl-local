# Phase 5 log: Off-boarding run 5 wired to the real components

Date 8 Dec 2026. Result: `smoke-phase5.sh` 43 of 43 (ALL CHECKS PASSED, 7 minutes, D156 reported as KNOWN, not counted), `smoke-phase4.sh` 84, `smoke-phase3.sh` 47, `smoke-phase2.sh` 36, `smoke-phase1.sh` 25, `smoke-phase0.sh` 20.
Stack after the run: 68 running containers, Mac memory free 48 to 56 percent (`memory_pressure | tail -1`), the four new containers use 216 MiB (backend), 136 MiB (WireMock), 13 MiB (UI), 13 MiB (shim).

## Sources and pins

- Service and UI: `/Users/barrynauta/src/spec-factory-runs/simpl-open-offboarding-run5/build/work` (backend Spring, UI Vue). The images `simpl-full-offboarding-be:run5` and `simpl-full-offboarding-ui:run5` are built from that folder by `offboarding/build-images.sh` (not the replaced tags). Source path and sha256 of the build contexts are in `state/offboarding-build.txt` (backend context fe8f8c4a..., UI context e271e3f3..., pom.xml 45414d6e..., package-lock.json 71bb1dc9...). The folder is untracked in git, so the checksum is the identity.
- Config names: `backend/src/main/java/eu/simpl/offboarding/support/Settings.java` (env), `web/Routes.java` and `web/ApiGate.java` (paths), `jobs/Jobs.java` (recovery, relay), UI `ui/src/router.ts`, `components/OffboardingDialog.vue`, `components/StatusFilter.vue`.
- Real components (as phases 1 to 4): identity-provider-be v3.0.5, security-attributes-provider, users-roles v3.0.4, catalogue-be v1.1.1 (`openapi/tier2-gateway/t2-fc-openapi.yaml` line 889 revoke), tier-2-gateway v3.0.7, authentication-provider-be v3.1.2-3 (`SimplProperties.java:37` OCSP cache default 30 s, `:208` Tier 2 session OCSP cache 5 m; `IdentityValidationServiceImpl.java:54` cached OCSP outcome), connector-be 1.1.3-offb31 (`offb31/README.md`, guard).
- WireMock 3.13.2 for the contract manager only. Design: `../FULL-STACK-PLAN.md` 1.6, 4 (row phase 5), 5.2, 5.3.

## What was built (all under full/)

`offboarding/` (build-images.sh, kc-init.py, ga-cert.sh + ga_cert.py, shim.py, db-init.sh, nginx.conf, wiremock/mappings/contract-manager.json, reonboard-provider.sh, ensure-provider.sh), `docker-compose.offboarding.yml` (fourth file in `.env` COMPOSE_FILE), `proxy/offboarding.Caddyfile`, `smoke-phase5.sh`, `smoke-helpers/phase5_ui.py`, and edits in `catalogue/gen.py`, `catalogue/set-ids.sh`, `agents/gen.py`, `agents-init.sh`, `up.sh`, `reset.sh`, `smoke-phase3.sh`, `smoke-phase4.sh`, `smoke-helpers/phase2_ui.py`. Deviations D60 to D71 are in README.md.

## Checks (smoke-phase5.sh, 43)

Wiring 14: build record, both images, four containers healthy, 401 without token at offboarding.simpl.test, UI served, Kafka topic `notifications`, database `offboarding`, service account with IATTR_M, guard settings in both EDCs, I10 mapping.
P1 API normal flow 21: shim status ACTIVE, agent from the credential CN, real IdP credential VALID, tokens, control calls (provider to authority 200, consumer to provider Tier 2 200), SD published and active in the real fc-service, off-boarding STOPPED (RD check FAILED, nothing revoked), the provider revokes its SDs through its own Tier 2 route (real `POST /self-descriptions/{id}/revoke`), second attempt COMPLETED (1 credential revoked, 1 account disabled), real IdP REVOKED, EJBCA OCSP revoked, real Users and Roles user disabled, fc ACTIVE count 0, shim OFFBOARDED, three refusal probes, search finds nothing, repeat answers 409.
P2 UI 7 steps plus 1: login of m.m (PKCE), list, a11y probe, detail, dialog (submit disabled below 20 characters), result "is offboarded" in 1.8 s, detail shows OFFBOARDED; shim says OFFBOARDED. Screenshots `screens/phase5/01` to `07`.
P3 forced 3 plus 1: contract manager answers 503 (WireMock mapping, removed afterwards), ACTIVE_CONTRACTS NOT_POSSIBLE, request by m.m, confirmation by e.j: FORCED; end: fresh provider ACTIVE.

## The D46 answer ("a revoked credential stays active in the IdP")

Revoking through `PATCH /tier1/v2/credentials/{id}` with REVOKED does revoke at EJBCA: the OCSP responder answers revoked at once and the real IdP lists the credential as REVOKED. So D46 does not keep the credential alive. What lets calls through is a cache window, not the IdP status:

- Right after the revocation the Tier 2 gateways still accept the old certificate. The authority Tier 2 gateway asks its Authentication Provider (`validateCredential`), which caches the OCSP outcome per credential id for 30 s by default (`SimplProperties` Ocsp defaultCacheTimeToLive).
- Measured by polling every 5 s from the revocation: A (provider to the authority Tier 2, X509 chain, OCSP) refused with HTTP 401 `Credential is revoked`, `certificateStatus REVOKED`, first seen 23 s after the revocation (the calls before it were cached 200). B (provider to the consumer Tier 2 `/contract`) and C (consumer to the provider Tier 2 `/contract`): HTTP 502 "The proxy could not establish a secure connection to the peer" from the participant proxy, first seen 24 and 25 s after the revocation. The TLS level refusal is seen at the proxy; I did not trace which exact check inside the proxy or gateway rejects (the proxy refreshes its trust material every 1 to 3 minutes, which may play a part), so the layer of B and C is stated as observed, not proven.
- The EDC guard (OFFB-31) refuses the provider's DSP requests as soon as the shim says OFFBOARDED (it caches only ACTIVE, fails closed), so the EDC path has no window beyond its configured cache seconds. Not exercised end to end here (no DSP request from the revoked provider was made after the revocation, the TLS layer already refuses it).
- The catalogue: the offering disappears from the consumer search at once (SDs REVOKED in the real fc-service).
- Window to remember: about 30 s (up to 5 min for a Tier 2 session, same property family) in which a revoked participant still passes the gateways. D46 is therefore about the credential list, not about live traffic.

## Run 5 known failures against the real stack

| Item | Shows against the real stack | How |
|---|---|---|
| D156 (answer differs from the read) | Yes, FIXED 9 Dec 2026 (see below) | POST answer `requestedAt` ...131902707Z against the read ...131903Z. Also on the forced confirmation answer. Reported as KNOWN in the smoke, not fixed. |
| D134 (recovery job does not log the attempt record) | FIXED 9 Dec 2026, now tested (P4) | needs a crash of offboarding-be in the middle of an attempt (an open attempt without end entry); the recovery code path is independent of the neighbours. Shim fault hooks (`POST /__shim/fault` mark, readback) exist for a later test. |
| a11y defect (StatusFilter) | FIXED 9 Dec 2026, axe in the smoke | `#status-filter-toggle` is labelled by `aria-labelledby="status-filter-aria status-filter-text"`, read back as 'Filter participants by status | All statuses'. The real stack does not change it. |
| Slow confirmForcedOffboardingRequest | Yes | 4.72 s measured against the real Tier 2 gateways and real IdP (run 5 reports about 3 s against stubs): the checks run again and the unavailable contract manager costs the retries PT1S and PT2S plus the real call time. |

## Failures and fixes during phase 5

1. Shim participant list total 10: the real IdP list parameter is `pageSize`, not `size`. Fixed.
2. The exchanged operator token was refused by the real IdP on PATCH (401): the claims of the Simpl plugin (`dsCredentialId`, `dsRoles`, `dsParticipantId`, `dsAttributes`, `dsPublicKey`) must be default scopes of client `offboarding-be`. Added in `kc-init.py`.
3. Real Users and Roles answered PUT `/users/{id}` with 406 to `Accept: application/json` (it only produces problem+json for that operation). The shim sends `Accept: */*`.
4. credentialId: the real id is `z` + base58btc(SHA-384 of the leaf certificate DER) (verified against a real credential); the build binds the Tier 2 certificate with another function (`z` + base58btc(0x12 0x20 + SHA-256 of the SPKI)). The shim reports the build's id in `agents[]` and uses the real id for the credential calls (D65). Without it the contract check was NOT_POSSIBLE.
5. EJBCA refused the GA certificate without C/O/OU in the subject; added. A bind mount race after `sed -i` gave "can't open /ga_cert.py"; retried.
6. UR user creation needed `roles: ["SIMPL_USER"]`; the token exchange needed an audience client (`offboarding-cli`, scope aud-offboarding-be).
7. Re-onboarding reused the key pair name `phase3-prov`; made unique under FRESH=1.
8. Phase 2 UI smoke: the new participant was past page 10 of the IdP participant list (every re-onboarding adds one); the helper pages up to 60 now.
9. Phase 4 smoke with a re-onboarded provider: the EDC keeps assets and policies of earlier providers and the smoke took `.[0]`, giving "Policy in the contract agreement is not equal to the one in the contract offer". The smoke now takes the contract definition whose policy carries the current AP id (D66).
10. After about 3 hours the Astro UIs `catalogue-ui-prov`, `catalogue-ui-cons` and `sd-ui-prov` hit their heap limit (`--max-old-space-size=192`, V8 fatal OOM) and stayed "unhealthy" without exiting. A `docker compose restart` of the three fixed it. Not caused by the Off-boarding wiring; more smoke runs shorten the time. Not changed.
11. A first `smoke-phase5.sh` run ended early because the script was edited while it ran (bash reads it incrementally). Do not edit the script during a run.

## Timings

Re-onboarding a fresh provider (`offboarding/reonboard-provider.sh`, key pair, CSR, EJBCA credential, install, set-ids with EDC recreate and gateway restarts): 127 to 138 s (P1 136 s, P2 132 s, P3 133 s, closing 138 s). `smoke-phase5.sh` complete: 6 min 59 s with three fresh providers. Off-boarding call of the normal flow: 0.5 to 1.0 s. Forced confirmation: 4.72 s. The UI off-boarding: 1.8 s.

## What is still shim or WireMock rather than real

- Shim: the status table (the real IdP has no participant status, D46), the agents list (CN of the credential), participant roles from SAP through the mapping table, catalogue counts from fc-service (filtered by issuer `did:demo:stub-issuer`, which is shared by every participant, so the count is stack wide, D69), Users and Roles pass-through, tier1 users by applicant e-mail.
- WireMock: only the contract manager I10 (always zero active contracts unless a smoke test programs a 503). I11 (the real Contract Manager) is not deployed.
- Real: Keycloak realm and token exchange, IdP credential PATCH, EJBCA revocation and OCSP, Users and Roles disabling (and the Keycloak user), fc-service revocation, Tier 2 gateways (for the contract route), EDC guard configuration, Kafka, Postgres.

## What Barry must do

Nothing is blocking. To run: `./smoke-phase5.sh` (about 7 minutes). The UI: `https://offboarding-ui.simpl.test:8443` (login m.m / Simpl-demo-1 after the two steps of `BARRY-SUDO-STEPS.md`; the second operator is e.j / Simpl-demo-1). The stack is left running with an ACTIVE provider.

## D156 fixed (9 Dec 2026)

Barry asked to fix D156. One line in the run 5 source: `DomainClock.now()` truncates to microseconds, the precision of PostgreSQL `timestamptz`, so every domain time (requestedAt, expiresAt, finishedAt) is the same in the answer and in a later read. The change is in `offboarding/patches/d156-domainclock.patch`; it is applied in the run 5 build folder, which `build-images.sh` copies, so a rebuild keeps it. It is a fix on top of run 5, not part of the run's own numbers; a run 6 regenerates it from the decision.
`smoke-phase5.sh` now counts D156 as two checks (create answer and confirmation answer against the read) instead of reporting it as KNOWN: 45 of 45 passed (9 Dec 2026, answer and read both `...05:33.905146Z` and `...02:12.916562Z`).

## D134 and the a11y defect fixed (9 Dec 2026)

Barry asked to fix both, as D156. Changes in `offboarding/patches/d134-a11y.patch`, applied in the run 5 build folder:
- D134: the recovery job now logs the attempt record (`"recovered":true`) through the same Audit component as every attempt.
- a11y: the arrow of `#status-filter-toggle` was the letter "v", which axe counts as text missing from the accessible name (`label-content-name-mismatch`, WCAG 2.5.3); now an SVG chevron. axe before: 1 serious violation on the participant list, after: 0.

New checks in `smoke-phase5.sh`: axe (WCAG 2.0/2.1 A and AA, axe-core 4.14.1 in `smoke-helpers/axe.min.js`, `smoke-helpers/phase5_axe.py`) on the participant list, and P4: the shim faults `mark` and `readback` leave an attempt without an end (answer 503, participant OFFBOARDING), the recovery job closes it as INTERRUPTED with recovered true and logs the record (seen within 150 s). Result 49 of 49, 13 minutes, four fresh providers.
Still a fix on top of run 5, not in the run's own numbers. Of the run 5 known failures against the real stack only the slow forced confirmation (4.7 s) remains; it is behaviour (checks run again with retries), not a defect.

## Run 7 on the full stack (11 Dec 2026)

`offboarding/run7/switch.sh run7` swaps the run 5 images for run 7 (Angular/EUI UI, Liquibase, new setting names; overlay `docker-compose.offboarding-run7.yml`, database `offboarding7`).
Three things were needed, none of them a change in the run 7 images:

- **Address guard (AD-25).** Run 7 refuses loopback, link-local, private and multicast addresses for the agent calls, not configurable. The Docker network is
  private (192.168.x), so attempt 2 stopped on ACTIVE_CONTRACTS with "address refused". Fix: network `agents7` in 198.18.172.0/24 (the benchmarking range, not
  private in Java's sense) with the two Tier 2 gateways on it, and `extra_hosts` in offboarding-be.
- **Chunked PUT bodies.** The run 7 RestClient sends the status change with `Transfer-Encoding: chunked`; the shim read an empty body and answered 400. Fix in `shim.py` body().
- **CSP of the UI (finding R7-CSP).** The image writes `connect-src 'self' ${KEYCLOAK_URL}`. The real Simpl Keycloak lives under `/auth`, and a CSP source with a path
  matches that exact path only, so the browser refuses the token call to `/auth/realms/...`; keycloak-js init fails silently, the list still loads (the shim needs no token),
  but there is no user, no role and no Off-board button. Run 7's own stack has Keycloak at a root URL, so its tests could not see it. Workaround: a deployment override of
  `security-headers.inc.template` (`offboarding/run7/`) with the Keycloak origin. For the factory: write the origin (scheme, host, port) into the CSP, and test the UI
  against a Keycloak with a context path.

API results of `smoke-phase5.sh` on run 7 after the first two fixes: 46 checks pass; the UI steps of `phase5_ui.py` still use the run 5 (Vue) selectors.
