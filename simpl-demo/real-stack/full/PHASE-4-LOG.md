# Phase 4 log: authority catalogue chain and the data parts of both agents

Date 8 Dec 2026. Result: `smoke-phase4.sh` 84 of 84, `smoke-phase3.sh` 47, `smoke-phase2.sh` 36, `smoke-phase1.sh` 25, `smoke-phase0.sh` 20, all ALL CHECKS PASSED.
`smoke-phase4.sh` was also run right after `smoke-phase3.sh` (which onboards a new consumer participant): `catalogue/set-ids.sh` re-aligned the EDC ids and the run passed.
Sources and tags are in `catalogue/gen.py` (header) and in the comment above every service in `docker-compose.catalogue.yml`: authority-gaia-x-edc 1.2.7 and authority-cc-chart v1.2.7, provider-data1 1.9.7, consumer-data1 1.9.12, provider-gaia-x-edc 1.2.8, consumer-gaia-x-edc 1.2.6, connector-be v1.1.3, sd-tooling-be v1.31.0, schema-sync-adapter-be v1.8.1, catalogue-client-be v1.27.0, edc-connector-adapter-be v1.19.2.

## What was done

1. **Generator** `catalogue/gen.py` writes `docker-compose.catalogue.yml` and `proxy/catalogue.Caddyfile`; `.env` COMPOSE_FILE has three files now. 29 new services (including the one-shots).
2. **Authority chain:** fuseki, schema-manager 1.0.2, quality-scoring-service 1.0.0 (the real data-quality-rules), federated-catalogue (catalogue-be 1.1.1, no Neo4j), catalogue-adapter (query-mapper-adapter-be 1.1.26), schema-manager-fe 1.8.0, `catalogue-bootstrap` one-shot, `stubs-min`. The chart names (`xsfc-service`, `adapter-service`, `schema-manager-service`, `quality-scoring-service`) are network aliases, so `config/t2gw.yml` stays verbatim. Five external routes were added to `config/gateway.yml` (application.yaml:300-316). The `/adapter` 500 of phase 3 (D30) is gone.
3. **Per agent:** EDC (connector-be 1.1.3 with the OFFB-31 patch), edc-connector-adapter 1.19.2, schema-sync 1.8.1, validation 1.21.1, catalogue-client-be 1.27.0, catalogue-client-fe 2.10.1. Provider only: simpl-files 1.4.0, sd-tooling-be 1.31.0, sd-tooling-fe 1.17.1. Consumer only: contract-consumption 1.25.1. Every service that needs an identity is pointed at the REAL Authentication Provider of its agent (`AUTHENTICATION_PROVIDER_SERVICE_URL`, EDC: `client.authenticationprovider.url`, no mocked attributes).
4. **EDC and the Tier 2 proxy:** `edc-trust-<x>` one-shot builds the truststore (D51), the EDC runs with `-Dhttps.proxyHost=tier2-proxy-<x>`. The data1 services call the Tier 2 gateway directly with the AP key pair and credential (that is how simpl-http-client-lib in these versions works).
5. **Agent routes** (`agents/gen.py`) now point at per-agent container names (D49); the agent gateways were regenerated and restarted.
6. **`stubs-min`** (`catalogue/stubs_min.py`): VC issuer and workflow definition only, logs every request. The registry glue, the authentication provider stub and the quality scoring stub of simpl-real are gone. Consent management is not needed by any flow (D43 unchanged).
7. `catalogue/set-ids.sh` (D50), called by `up.sh` and `smoke-phase4.sh`.
8. `smoke-phase4.sh` (84 checks) and `smoke-helpers/phase4_ui.py` (5 steps, screenshots in `screens/phase4/`).

## Checks (smoke-phase4.sh)

Authority chain (containers, health, real quality scoring, bootstrap, schema manager UI, Tier 1 external routes with and without token) 19; mTLS towards the authority Tier 2 (the `/adapter` route, ABAC) 4; both agents' data parts up (containers, EDC APIs, proxy flags, real AP) 22; schema flow 6; self-description (files, publish or reuse, validation, quick and advanced search as consumer, refusal for the provider) 7 to 11; EDC provider and consumer catalogue 6; negotiation and transfer (catalogue, FINALIZED on both EDCs, agreement, COMPLETED) 8; stubs-min log 8; browser 6.

## Failures and fixes

- **EDC health check:** `/api/check/health` is 404 in this build; the check is now any HTTP answer on the management port.
- **sd-tooling finalize 500 `files.simpl.test: Name or service not known`:** the SD payload of simpl-real points at `http://files.simpl.test/...` and sd-tooling resolves it (hash of the document). Payload now uses `https://files.prov.simpl.test:8443/static/pdf/...` (D58).
- **Negotiation stuck in REQUESTED, provider log "Policy in the contract agreement is not equal to the one in the contract offer":** the adapter puts the AP participant id into the policy as `odrl:assigner`, the EDC agreement carries `edc.participant.id` (was `prov`). Fixed by D50.
- **After recreating the EDCs the catalogue request gave 502 and the agreement could not be delivered ("Connection refused: edc-cons/<old ip>"):** the Tier 2 gateways keep the old container IP. They are restarted (provider, then consumer) by `set-ids.sh`.
- **Transfer 400 `emailEncryptionKey required`:** the transfer body of this contract-consumption version needs `emailEncryptionKey`; `consumerKey` of simpl-real is not accepted.
- **Smoke script:** `hc` was used inside `bash -c` without being exported (checks failed or passed vacuously); now `export -f hc`. Authority users have password `Simpl-demo-1` (set in phase 1), not `password`.
- Nothing else needed relaxing: the Tier 1 backends keep `WEB_MVC_BEARER_TOKEN_REQUIRED=true`, the AP memory limit of 896 MiB held (863 and 882 MiB).

## Timings (approximate, emulated amd64)

Bringing the catalogue chain up from the running phase 3 stack: authority chain about 4 minutes (federated catalogue 60 to 90 s, Fuseki and schema manager 30 s), data parts about 3 minutes. First schema sync within a minute of the AP being healthy. SD finalize 2 s, publication 1 s, negotiation to FINALIZED about 5 s, transfer COMPLETED about 6 s. `smoke-phase4.sh` about 90 s (browser steps 10 s). Four smokes 0 to 2 about 3 minutes, phase 3 about 100 s.

## Memory (docker stats, after the last smoke run)

64 simpl-full containers running, 22.0 GiB used by them (14.5 GiB after phase 3, so 7.5 GiB for phase 4, less than the 9 to 10 GiB estimated); the Mac had 57 percent memory free. Per service (MiB): EDC 338 and 344, edc adapter 386 and 419, sd-tooling 440, catalogue-client-be 410 and 422, contract-consumption 402, schema-sync 596 and 597 (limit 768), federated catalogue 563, schema manager 357, quality scoring 323, fuseki 198. Biggest overall still EJBCA 988, APs 863 to 887, Keycloaks 690 to 740.

## Open for phase 5 (off-boarding wiring)

- The membership guard of OFFB-31 (`simpl.membership.status.url`, `simpl.membership.address.map`) is off here. The EDC participant id is now the AP id (D50), so the address map can use `https://tls.participant.<x>.simpl.test:8443/edc/protocol=<AP id>`.
- The EDCs reach each other through the real proxy and Tier 2 gateway, so an off-boarded participant is refused at three places: Tier 2 (credential revoked), EDC (OFFB-31 guard), catalogue (search). Phase 5 has to decide which of these the off-boarding build revokes.
- A participant onboarded again (phase 3 smoke) changes the AP id: run `catalogue/set-ids.sh` (it recreates both EDCs and restarts the Tier 2 gateways).
- Vocabulary manager (D53) and the SD UI wizard to the last step (D56) are open.

## After phase 4: two flaky checks fixed (main session, 8 Dec 2026)
- smoke-phase1 check 6 failed now and then: `bash -c "echo '$T2' | grep ..."` pastes openssl s_client output into single quotes, and the random session ticket dump can hold a `'`. New helper `contains` in lib.sh (grep on a here-string); all such checks in smoke-phase1.sh use it. The same pattern is still in smoke-phase2/3/4.sh on texts without random bytes (JSON, certificates, logs); convert them if one ever flakes.
- phase-b/smoke-b.sh "notary sees the request in the list" read only one page of onboarding requests; after many smoke runs the request fell off it. It now reads every page. The same check in ../iaa/smoke.sh (outside full/) was left as it is.
