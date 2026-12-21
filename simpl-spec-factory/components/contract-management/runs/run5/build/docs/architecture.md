# Architecture

## Building blocks

```
              Keycloak (JWT)                      Connector (EDC, stub)
                   |                                  |  X-Api-Key CONNECTOR
 Contract UI front end                                v
   |  JWT       +---------------------+  PATCH accept/reject  +------------------------+
   +----------->| Contract UI backend |---------------------->|   Contract Manager     |
                |  offer copy, timer  |<----------------------|  usage contract owner  |
                +---------------------+  POST /contractOffers +------------------------+
                         |                                      |    |    |    |    |
                    PostgreSQL                         PostgreSQL MinIO Kafka |  neighbours
                  (contract_ui)                     (contract_manager)  (email)  VC Issuer, Signer,
                                                                                 wallet, Consent,
                                                                                 counter-party,
                                                                                 participant directory
```

- **Contract Manager** (`backend/contract-manager`, port 8085, base `/contract/v1`) owns the usage contract (D2, D3): establishment, validation, signing, lifecycle, reads, statistics, Contract Clause documents.
- **Contract UI backend** (`backend/contract-ui`, port 8086, base `/contract-ui/v1`) keeps a presentation copy of each offer for the front end and runs the offer timeout (D15). Every decision goes to the Contract Manager first (D14); the copy follows.
- **Shared code** (`backend/common`) holds security, error format, input rules, paging, outgoing calls, correlation and health. It is compiled into both services.

Layers in each service: `web` (controllers, input parsing), `service` (flows, commit points), `domain` (state rules, no framework), `persistence` (SQL through `JdbcClient`), `client` (neighbours), `config`.

## Security

- Users: Keycloak JWT, roles `CONTRACT_READ` and `CONTRACT_WRITE` (D26). Audience checked.
- Machines: `X-Api-Key`, one key per caller (CONNECTOR, UI_BACKEND, MONITORING on the Contract Manager; CONTRACT_MANAGER on the UI backend), compared in constant time. Each key reaches only its caller's operations (D50).
- Order of checks (D28): 401, 405, 406, 415, 413, 400, 403, 404, 409. Media and size checks run in an interceptor; role and key checks run after input validation.
- Content from the other party: HTML allow list refused, never cleaned; VCs parsed as JSON only (D30).
- Public without credentials: `/health`, `{base}/health`, the API files, `/actuator/prometheus` (DEVIATIONS 5). No CORS.

## Establishment (BP07)

Provider side: existence check (`INITIATED`) then create (`CREATED`, offer sent through the connector) then the Consumer's signed offer arrives on `PUT /verifications/{id}` (validation `PENDING`, then `SUCCESS`, `REJECTED` or `FAILED`) then the Provider signs (`FINALIZING`) then the connector confirms with `PATCH .../status FINALIZED` (`FINALIZED`, `ACTIVE`, D40).

Consumer side: offer arrives (`POST /contractOffers/{id}`, the UI backend copy is created first) then accept (issue, sign, wallet, `/signed/{id}/true`, then commit: D33, D42) then the Provider's VC arrives on `PUT /verifications/{id}`, is validated and stored in the wallet (`FINALIZED`, `ACTIVE`).

A reject calls `/signed/{id}/false` and terminates. The establishment timeout job (D41) ends records that do not progress; the offer timeout job (D15) rejects open offers through the Contract Manager.

## Connector notifications

`POST {CONNECTOR_URL}/notifications/{contractNegotiationId}`, sent after the commit with 3 retries (1 s, 2 s, 4 s). Body:

```json
{"type": "<type>", "contractNegotiationId": "...", "occurredAt": "2026-12-18T10:00:00Z", "payload": {}}
```

| type | sent when | payload |
|---|---|---|
| EXISTENCE_CHECK_COMPLETED | existence check done | `activeContractFound`, `contractAgreementId` when found |
| OFFER_CREATED | Provider created the offer | offer fields: ids, names, `humanReadable`, `hash` |
| USAGE_CONTRACT_OFFER_SIGNED | Consumer accepted and signed | `credential` (the signed VC) |
| USAGE_CONTRACT_SIGNED | Provider signed | `credential` |
| USAGE_CONTRACT_CONFIRMED | Consumer validated and stored | `contractAgreementId` |
| NEGOTIATION_TERMINATED | validation REJECTED or establishment timeout | `rejectionReason` |
| VALIDATION_FAILED | technical failure of a validation | `rejectionReason` TECHNICAL_VALIDATION_ERROR, `detail` |

Other connector calls: `POST /signed/{id}/{true|false}` (D13, D14).

## Email notification (D20, D51)

After a REJECTED validation on the Provider side, an `EmailNotification` CloudEvent goes to Kafka topic `notifications` (binary mode, `ce_type eu.simpl.contract.notification.email.v1`, `ce_correlationid`). The address comes from the participant directory. See `asyncapi.yaml`.

## Lifecycle (D7, D22, D43, D44)

`POST /usageContracts/{id}/actions` checks the D7 table, sends the action to the counter-party first (`POST {COUNTERPARTY_URL}/usageContracts/{id}/lifecycleMessages`, message id UUID v5 over id, action and version), then stores the new state. Incoming messages are accepted only from the recorded counter-party id and only for actions that party may take; a repeated message id changes nothing.

## Failure behaviour

- Dependencies: 2 s connect, 5 s read, circuit breaker per neighbour, no retry inside a request; a failure answers the 500 problem (D27, D32).
- Store: JDBC socket timeout 5 s, pool wait 2 s; a store failure answers 500; health answers 503.
- Overload: bounded executor with caller-runs backpressure; a committed change never answers 500 because a queue is full.
- Consent Management down: details are returned without the consent assertion (D23).
