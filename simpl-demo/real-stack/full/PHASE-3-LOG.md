# Phase 3 log: provider and consumer agent (IAA part)

Date 8 Dec 2026. Result: `smoke-phase3.sh` 47 of 47, `smoke-phase0.sh` 20, `smoke-phase1.sh` 25, `smoke-phase2.sh` 36, all ALL CHECKS PASSED.
Sources: provider-iaa-chart v1.9.25 and consumer-iaa-chart v1.9.26 (`cross-cutting/agents/agent-iaa/`), read with `git show <tag>:<path>`; component versions as the authority.

## What was done

1. **Kafka (D23, now D39).** Redpanda replaced by `apache/kafka:4.1.1` (KRaft), the plan's option, pattern from `spec-factory-runs/simpl-open-offboarding-run5/build/work/docker-compose.yml:99-125`. PLAINTEXT 9092 for the existing clients, SASL_PLAINTEXT 9093 (PLAIN) for the Simpl services, as the chart values use SASL for the Authentication Provider, Users and Roles and the Tier 2 proxy. The authority Tier 2 proxy now consumes `iaa.auth.` credential-updated with SASL (log: consumer started). Existing clients reconnected on their own. smoke-phase0 changed: the `rpk` check became three checks (PLAINTEXT, SASL login, wrong SASL password refused).
2. **Generator** `agents/gen.py` writes the compose file and configs of both agents from the chart tags (D40). Per agent: Keycloak plus a keycloak-config-cli one-shot with the real `participant.yaml` and the real plugin (D42), Authentication Provider, Users and Roles, Tier 1 gateway, Tier 2 gateway (mTLS on its own, alias `tls.participant.<x>.simpl.test`), Tier 2 proxy, two front ends. Caddy routes `participant.be/fe.<x>` and `simpl.<x>`.
3. **Agent init order as in the charts:** Keycloak and config, Authentication Provider, Users and Roles, Tier 1 gateway, then the Tier 2 gateway and proxy wait for the credential (the init container `check-authentication-provider` became a wait loop, D41), which `agents-init.sh` installs.
4. **`agents-init.sh prov|cons`:** passwords for m.t, e.j, m.m and the applicant, template (D45), onboarding by API with the real onboarding (request, ValidDoc.pdf, submit, notary approve), participant attributes in the SAP for the consumer, key pair and CSR in the agent AP, CSR and credential at the authority IdP (EJBCA), install in the agent AP, attribute sync, role to attribute mapping in Users and Roles. Idempotent. `UI_CREDENTIAL=1` stops after the onboarding for the UI run.
5. **UI run** `smoke-helpers/phase3_ui.py` (Playwright, same browser setup as phase 2): landing, a.w logs in on the consumer agent UI, generate key pair, download CSR, the applicant uploads the CSR on the onboarding UI and downloads the credentials, a.w installs them in the agent UI, the AP reports them as active. Screenshots `screens/phase3/` (13 pictures).
6. `up.sh` runs `agents-init.sh` for both agents after `docker compose up`; `reset.sh` also removes `state/agents`.

## Checks (smoke-phase3.sh)

Per agent: 7 containers healthy and the proxy running; `/participant` returns the organisation and id; `/credentials/active` is issued by OnBoardingCA, valid, CN `tls.participant.<x>.simpl.test`; plugin login (provider `d.c`, consumer `m.b`; the consumer realm has no `d.c`) gives a token with `participant_id` equal to the AP participant, `client-roles`, `credential_id`, `identity_attributes`; `j.r` token carries attributes; proxy `GET /cert` answers 200.
mTLS to the authority Tier 2 `/authApi/v1/info/version`: consumer through its proxy 200; provider (no CONSUMER) 403; direct call without client certificate 403 (the gateway answers, no TLS error). ABAC on `/adapter/participants/resourceDescriptions`: consumer `j.r` 403, provider `j.r` passes the ABAC (500 "Failed to resolve adapter-service", the adapter is phase 4). After the UI flow the consumer's mTLS call is 200 again with the credential installed through the UI.

## Failures and fixes

| Problem | Cause | Fix |
|---|---|---|
| T1 gateway of the provider did not start | route `consent-management-V1` has the placeholder `${consent-management.url}` | env `CONSENT_MANAGEMENT_URL` (D43) |
| `docker compose up` calls over 120 s | slow starts, emulation | `timeout 100` and health polling |
| agents-init: token of e.j empty | my `KC=` variable overwrote lib.sh's `KC` | removed |
| Plugin login gave no `identity_attributes` | roles had no attribute mapping | `PUT /roles/{id}/identityAttributes` in `agents-init.sh` (D45) |
| 401 "Invalid JWT token / Missing required claims" on approve, intermittently | Postgres at 100 of 100 connections, plugin could not read roles, token without `credential_id` | login retry in `agents-init.sh`, `max_connections=400` (D44) |
| UI: CSR upload 403 "Active credential already present" | a revoked credential stays active in the IdP; the UI also disables the upload once the request has a credentialId | UI run on a fresh participant (D46); revoking and forcing the pointer by SQL was tried and dropped |
| UI: wrong first row, install dialog locators | five requests per page, two file inputs | applicant email per run, `input[type=file]` |
| smoke script: provider checks used consumer data | macOS bash 3.2 has no associative arrays | functions instead |

## Timings (approximate, emulated amd64)

Agent stack start, Keycloak imports and healthy: a few minutes per agent. `agents-init.sh` per agent about 1 minute (credential install accepted at attempt 1). UI flow about 12 s of browser steps. `smoke-phase3.sh` about 100 s in total (the UI run plus the onboarding in front of it). smoke-phase0 to 2 together about 30 s.

## Memory (docker stats, after the last smoke run)

41 simpl-full containers running, 14.5 GiB used by them (limits in `docker-compose*.yml`); VM 40 GiB total, 17.5 GiB free, 21.6 GiB available. Biggest: EJBCA 985 MiB, authority AP 869 MiB, consumer AP 866 MiB (limit 896, close), Keycloaks 640 to 730 MiB, Spring backends 620 to 640 MiB of 768, Kafka 476 MiB, Postgres 220 MiB. Watch the three APs: they sit at 97 to 99 percent of their limit.

## Open for phase 4

- Consent management (D43), adapter service and the catalogue chain behind `/adapter` and `/fc` (D30).
- Participant list in the SAP and users-roles UIs of the agents were not driven through the browser, only the agent settings and the onboarding flow.
- AP memory is tight at 896 MiB; raise if phase 4 adds load.
