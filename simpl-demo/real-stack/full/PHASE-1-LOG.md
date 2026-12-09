# Phase 1 log: authority agent, full IAA

Date 8 December 2026. Effort: about 45 minutes of building and testing, plus two clean starts of 6.5 to 7 minutes each (plan estimate 12 hours, range 8 to 18).
Result: `smoke-phase1.sh` prints ALL CHECKS PASSED (25 checks, covering plan checks 1 to 7). Check 8 (the vault mode stretch) was skipped.
Both stop points passed at once: EJBCA came up with its CAs on the first run (no fallback to a hand-run `ejbca.sh` was needed), and the Authentication Provider returned the authority participant and an active credential on the first initialisation.

## Order of work and timings (wall clock, 8 Dec)

| Step | Time | Note |
|---|---|---|
| Images pulled (9 Simpl images, caddy, openbao, redpanda, redis) | about 3 min | in the background while the compose file was written |
| EJBCA first start (ejbca-preconfig 1.0.3, emulated amd64) | about 5.5 min until the keystore reached the shared folder | WildFly start plus the preconfig script, as the plan feared (3 to 6 min) |
| Keycloak, AP, SAP, IdP, T1 gateway | up within 90 s of each other | Keycloak 26.4.7 is arm64 native |
| Users and Roles, Onboarding | about 60 s after the T1 gateway was healthy | |
| authority-init | 15 s | eight calls, EJBCA enrolment over mutual TLS worked first time |
| Tier 2 gateway, Tier 2 proxy | about 60 s | |
| Clean start 1 (`reset.sh`, `up.sh`) | 347 s to onboarding healthy | init failed on step 7, see problem 6 |
| Clean start 2 | 393 s to onboarding healthy, init succeeded on attempt 2 | |

## Problems in order, and the fixes

1. **Port 443** (phase 0, D21). Every URL in this phase carries `:8443`, so the issuer is `https://authority.be.auth.simpl.test:8443/auth/realms/authority`. The Tier 2 gateway listens on 8443 (`SERVER_PORT=8443`); the chart maps 443 to 9443.
2. **Caddyfile edited after the proxy started**: the single-file bind mount kept the old inode (the proxy still sent to port 8080). Restart fixed it. The Tier 1 gateway listens on its own default port 9000 (tier-1-gateway application.yml `server.port: 9000`), not 8080.
3. **Users and Roles first start**: `502` from the public Keycloak URL, because of problem 2. After the fix it synced 15 realm users (`spring.liquibase.contexts: test`).
4. **Keycloak discovery without `/auth`**: with `KC_HOSTNAME_BACKCHANNEL_DYNAMIC=true` (copied from iaa phase B) the `token_endpoint` lost `/auth`. Removed, the chart does not set it.
5. **Tier 2 proxy**: `AccessDeniedException /app/certs/_ca` (image user 1001, fresh named volume). Runs as root now (D22). Then it boots but its Kafka consumer insists on SASL PLAIN and Redpanda does not offer it. Left as is (D23); the proxy serves its certificate, HTTP and SOCKS ports.
6. **Clean start 1: authority-init failed on step 7** with `400 The provided credential is not valid, status is UNKNOWN`. The AP checks the new credential through OCSP (via the Tier 1 gateway to EJBCA) and EJBCA answered UNKNOWN for a certificate issued seconds before. It worked in the first (warm) run and when retried by hand a minute later. Fix: `init.py` retries step 7 (D31). Clean start 2 needed exactly one retry.
7. **`phase-b/smoke-b.sh` waited six minutes in a loop** because it sourced `lib.sh` after `cd` with a relative path, so the `curl` wrapper was missing. Fixed with an absolute `HERE`.
8. **`smoke-phase0.sh` flaky once phase 1 ran**: the real Tier 2 gateway and the probe container both held `tls.authority...`, DNS rotated between them. The probe now uses `tls.probe...` when the gateway is up.
9. Container memory limits: IdP, Users and Roles and SAP sit at 575 to 600 of 640 MiB. No OOM so far, but there is no headroom. Raise to 768 if one dies.

## The seven plan checks

| # | Plan check | Result |
|---|---|---|
| 1 | `ejbca.sh ca listcas` shows SimplCA and OnBoardingCA (and ManagementCA) | pass |
| 2 | AP `GET /participant` returns the authority, `/credentials/active` returns a credential for `tls.authority.auth.simpl.test` | pass |
| 3 | IdP lists the authority participant with a VALID credential, issuer OnBoardingCA | pass |
| 4 | OCSP request to `https://authority.be.auth.simpl.test:8443/ocsp` answers good | pass (the unverified plan item is now settled: EJBCA answers OCSP after the preconfig) |
| 5 | Password grant for `m.t` through the real plugin: `client-roles`, `identity_attributes`, `participant_id`, issuer | pass. `identity_attributes` is an empty list (the authority participant has no identity attributes); issuer carries `:8443` |
| 6 | Tier 2 gateway answers TLS with a chain credential, OnBoardingCA, SimplCA (verified against SimplCA) and refuses a client without certificate | pass. The refusal is HTTP 403 after the handshake, not a TLS alert |
| 7 | Phase A and B checks on the new names | pass, 57 of 57 (`phase-b/smoke-b.sh`) |
| 8 | AP in vault mode against OpenBao (stretch) | not done |

Other facts settled (were unverified in the plan): the EJBCA public port 8080 and mutual TLS port 8443 inside the image; the `kubectl` shim works; plugin 2.9.2 runs in Keycloak 26.4.7 without the eidas and oid4vp jars; the AP strict FQDN check accepts `simpl.test`; the SuperAdmin keystore alias `superadmin` (case insensitive in PKCS12) and truststore password `changeit` are accepted by the IdP; the authority reaches its own Tier 2 gateway through mTLS with its own credential and ephemeral proof (`GET /tier1/v2/trustedAuthorities` returns 200 after the gateway is up).

## Measured memory of the running stack (`docker stats --no-stream`, after the second clean start and both smoke tests, MiB)

| Container | MiB | Container | MiB |
|---|---|---|---|
| ejbca | 995 | tier1-gateway | 423 |
| authentication-provider-be | 640 | tier2-gateway | 491 |
| keycloak | 601 | tier2-proxy | 263 |
| identity-provider-be | 600 | postgres | 159 |
| users-roles-be | 592 | kafka | 87 |
| onboarding-be | 588 | proxy | 19 |
| security-attributes-provider-be | 576 | openbao | 27 |
| | | redis x3 | 13 |

Total about 6.0 GiB for 17 long-running containers (plan estimate for the same parts: 5.93 GiB authority IAA plus 0.76 GiB infrastructure; the infrastructure is cheaper than estimated, the Spring services match). Free memory on the Mac stayed above 80 percent throughout. Other containers on the host (graphiti-neo4j and onecli-gateway) are not part of this stack.

## State left behind

The stack is running (project `simpl-full`): 17 long-running containers and three finished one-shots (certgen, openbao-seed, authority-init). `certs/` holds the local CA, `state/ejbca-out/` the SuperAdmin keystore. Everything is uncommitted. `simpl-iaa`, `simpl-real` and the demo projects were not started, stopped or touched.
