# Test stack (compose project offb-factory-run6)

Start with `bash stack.sh up` (`docker compose up -d --build --wait`). Commands: `up`, `down` (removes volumes, clean
state), `images`, `store-down-up`, `store-down-down`. `smoke.sh` runs the finish-line smoke test.

## Pieces

| dir / service | what it is |
|---|---|
| `certs/` (service `certs`) | One-shot alpine job. Generates, only if the volume has none, a test CA, the GA client certificate (`/certs/ga-client.crt`, `ga-client.key` as PKCS#8 PEM, `ca.crt`), a P-256 server certificate per host (`/certs/agents/<host>.crt`) for agent-01..agent-60.example, agent-default.example, agent-private.example, and a self-signed certificate for agent-untrusted.example. Every run it recomputes the credentialIds, writes the nginx configs and the WireMock seed mappings (volume `seed`). |
| `agents-tls` | nginx, one server block per host (SNI), client certificate required (test CA), proxies to `agents:8080` with `Host` kept. `resolver 127.0.0.11 valid=10s` and a variable in `proxy_pass` (E119). Aliases on `participants`. `agent-untrusted` and `agent-private` are the same config for one host; private is on `internal` only. |
| `agents` | WireMock (image of `stubs/`) behind the nginx servers. Seed: `agent-default.example` answers `GET /contract/v1/activeContractSummary` with 0 agreements, 0 negotiations, `countedAt`; every other host has no mapping (404, D108); the fixture `GET /test-fixtures/agent-credential-id/{host}` (text/plain). Host port 8481. |
| `stubs` | WireMock 3 with response templating and the stateful extension (below). Seed mappings (priority 9, so tests' mappings at the default priority 5 win) for participant ids `5a0e0000-*` and `10ad0000-*`: ACTIVE, both roles, not authority, one agent agent-default.example with its credentialId (VALID), one VALID credential, catalogue 0, Onboarding tier1Users with one user id (`5a0e0000-0000-4000-8000-0000000000a1`), Users and Roles GET (enabled) and PUT (204 as the published contract). Host port 8480. `POST /__admin/mappings/reset` brings the seeds back. |
| `keycloak/` | `gen_realms.py` writes `realm-simpl.json` and `realm-other.json` (re-run after editing). Keycloak 26.4 `start-dev --import-realm`. Users: password is name + `-pw`. |
| `postgres/init.sql` | roles `offboarding_owner` (owns database and schema public), `offboarding` (app), `offboarding_retention` (password `offboarding_retention-pw`); table grants come from the backend's Liquibase. |
| `kafka` | one KRaft broker; the health check creates topic `notifications` if absent, so healthy means the topic exists. |

## Stateful Identity Provider stub (E113, E116, E124)

`stubs/ext/` is a WireMock global `ResponseTransformerV2` (`StatefulIdpTransformer`), active for paths under `/idp/tier1/v2/`.
It post-processes the answer of whatever mapping matched:

- `PUT /participants/{id}/status` answered 2xx with OFFBOARDING or OFFBOARDED: status remembered per participant; later
  getParticipant, getParticipantStatus, listParticipants (and the PUT answer) show it.
- `PATCH /credentials/{credentialId}` answered 2xx with SUSPENDED, REVOKED or VALID: status remembered per participant and
  credential. The participant is the one that last read that credential id in the same `X-Correlation-Id` (fallback: last reader
  at all; readers are credential list reads and getParticipant agents). Later credential list reads apply it: an item moved out
  of the `status` filter disappears and shows up in the list of its new status (from the last item the stub served). A
  REVOKED credential stays REVOKED. Items without remembered state are returned exactly as the mapping says.
- State is per participant, so a credential id used by an earlier participant is fresh for a new participant (E124). Memory only
  (50 000 entries, LRU); a stubs restart forgets it.

## credentialId (D119)

`certs/credid.py <cert.pem>` prints `z` + base58btc(0x12 0x20 + SHA-256(DER SubjectPublicKeyInfo)) (47 characters here). The
values of all hosts are in the certs volume (`/certs/credential-ids.tsv`) and served by the agents fixture.
