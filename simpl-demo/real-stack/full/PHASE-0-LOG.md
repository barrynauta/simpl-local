# Phase 0 log: foundations (proxy, local CA, shared infrastructure, OpenBao)

Date 8 December 2026. Effort: about 25 minutes of building and testing after reading the plan (plan estimate 3 hours, range 2 to 5).
Result: `smoke-phase0.sh` prints ALL CHECKS PASSED (18 checks).

## What was built

- `certgen/gen.sh`: local CA (RSA 4096, 10 years), one server certificate with 19 explicit `simpl.test` names, JVM truststore `certs/cacerts` (JDK cacerts plus the CA). Runs in `eclipse-temurin:21-jre` (openssl and keytool are both there). Idempotent.
- `proxy/Caddyfile`: Caddy 2 with the local certificate, one site so far. Network aliases for all 19 names on the proxy container.
- `init/01-databases.sh`: 22 databases, one owner each, name = user = password.
- Redpanda v24.2.7 (PLAINTEXT), three Redis 7.2 (one per agent, password `redis`).
- OpenBao 2.7.3 dev node and `openbao/seed.sh` (KV v2 at `secret/`, paths as the charts write them).
- `smoke-phase0.sh`, `lib.sh`, `smoke-helpers/Fetch.java`.

## What failed and how it was fixed

1. **Port 443 is not free on this Mac.** My first check (`lsof -iTCP:443 -sTCP:LISTEN`, as the task said) showed nothing because the listener belongs to another user. The Mac runs OrbStack (not Docker Desktop), and OrbStack's own HTTPS proxy holds `*:443`.
   Symptoms: `curl` to `127.0.0.1:443` timed out (connections stuck in SYN_RCVD), `[::1]:443` reached something that answered `tlsv1 alert internal error`. `netstat -an` still showed `*.443 LISTEN` with the proxy container stopped, which proved it.
   Fix: the plan's fallback. Publish `127.0.0.1:8443`, put `:8443` in every URL, also inside containers, and let Caddy listen on 8443. Deviation D21. The Keycloak issuer therefore carries the port. It also removes the unverified "non-root bind to 443" risk of the Tier 2 gateway.
   Note: `0.0.0.0:8443` is also taken (a Tailscale address listens on 8443), so the publish is bound to loopback, which is also the safer choice.
2. `docker compose up` printed that the Caddyfile edit did not take effect after a later change: a bind-mounted single file keeps its old inode when an editor replaces the file. `docker compose restart proxy` fixes it. Remember it for every Caddyfile change.
3. The "client without the CA is refused" check passed for the wrong reason (connection failure). It now asserts curl exit code 60.
4. OpenBao used 89 of 128 MiB. Limit raised to 192 MiB.

## Checks (all pass)

Mac to proxy with `--resolve` and `--cacert`; certificate lists 19 names; no CA gives curl exit 60; a container reaches the name through the alias and resolves it to the proxy; a JVM (`Fetch.java` with `certs/cacerts`) gets `200 ok` and fails with PKIX without the CA; a probe container with the alias `tls.authority.auth.simpl.test` resolves to itself and not to the proxy; `bao kv get` returns seeded values; 22 databases; an owner logs in; three Redis answer PONG; Redpanda healthy.
Once phase 1 runs the real Tier 2 gateway owns that alias, so the smoke test then uses `tls.probe.auth.simpl.test` for the probe (found as a flaky check, fixed).

## Measured memory (`docker stats --no-stream`, MiB)

| Container | MiB |
|---|---|
| proxy | 11.6 |
| kafka (Redpanda) | 76.3 |
| postgres (idle) | 28.8 |
| openbao | 89.0 |
| redis x3 | 5.4, 5.7, 4.9 |
| Total, phase 0 | about 0.22 GiB |

Free memory on the Mac stayed above 80 percent (`memory_pressure`).
