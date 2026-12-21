# API notes

The decided contracts are served by the running services and kept in the sources:

* `contract-manager/src/main/resources/openapi/openapi.yaml`, served at `GET /contract/v1/openapi.yaml`
* `contract-manager/src/main/resources/openapi/asyncapi.yaml`, served at `GET /contract/v1/asyncapi.yaml` (D51)
* `contract-ui/src/main/resources/openapi/openapi.yaml`, served at `GET /contract-ui/v1/openapi.yaml`

Both OpenAPI files have `info.version: 2.0.0` on the `/v1` paths (D49). They are generated from the input files by `tools/gen_openapi.py`, which applies the decisions: the removed `PUT .../update` (D37), the new operations (usage contracts, lifecycle messages, statistics, documents), RFC 9457 problem answers on every operation, the create body of D12 and D38, the offer URL answer (D56) and the PATCH answer (D54).

## Credentials (D26, E2, E3)

| Caller | Header | Operations |
|---|---|---|
| Connector and counter-party | `X-Api-Key: CM_API_KEY_CONNECTOR` | agreements, credentials, verifications, offer receipt, lifecycle messages |
| Contract UI backend | `X-Api-Key: CM_API_KEY_UI_BACKEND` | `PATCH /contractOffers/{id}/{accept or reject}` |
| Monitoring | `X-Api-Key: CM_API_KEY_MONITORING` | `GET /reporting/contractStatistics` |
| Users | `Authorization: Bearer <token>` (CONTRACT_READ, CONTRACT_WRITE) | usage contracts, lifecycle actions, documents, UI backend offers |
| Contract Manager | `X-Api-Key: UI_API_KEY` | UI backend `POST /contractOffers/{id}` |

Each operation takes one kind of credential (D26): an API key for service operations, a bearer token for user operations. A credential of the other kind counts as no credential and answers 401. A valid key on an operation it is not allowed for answers 403; a token without the needed role answers 403; anything else without valid credentials answers 401 with `detail: "Missing or invalid credentials"` and `WWW-Authenticate: Bearer`.

## Error answers (D27, D29, D60, D61, D63)

Order: 401, 403 is checked after 404 for an unknown path and 405 for a known path with another method (with `Allow`), then 406, 415, 413, 400, 404 for an unknown object, 409. Problem types:

| Status | type |
|---|---|
| 400 | `urn:problem-type:simpl:badRequest` (field errors in `errors[]`) |
| 401 | `urn:problem-type:simpl:unauthorized` |
| 403 | `urn:problem-type:simpl:forbidden` |
| 404 | `urn:problem-type:simpl:notFound` |
| 405 | `urn:problem-type:simpl:methodNotAllowed` |
| 406 | `urn:problem-type:simpl:notAcceptable` |
| 409 | `urn:problem-type:simpl:conflict` |
| 413 | `urn:problem-type:simpl:payloadTooLarge` |
| 415 | `urn:problem-type:simpl:unsupportedMediaType` |
| 500 | `urn:problem-type:simpl:internalServerError` |

Every problem carries `correlationId`. 500 details are fixed texts: "The data store is unavailable", "<neighbour> unavailable", wallet texts of D19, or "An internal error occurred; quote the correlationId". No stack trace or class name leaves the service.

## Interpretations worth knowing

* `GET /agreements/search` matches the template `GET /agreements/{contractAgreementId}` and answers 400 (not a UUID), not 405.
* A path with a known prefix but no operation (`/contractOffers/{id}/update` with PUT) answers 405.
* The Consumer side's `POST /contractOffers/{id}` treats a 409 from the UI backend as "already presented" and continues.
* An inbound lifecycle message for an action the sender's side may not take answers 403; a message that does not fit the state answers 409.
* Reasons and names are plain text (D30): stored as given, returned JSON-encoded, never interpreted as HTML. Text like `<b>` is kept as is. Control characters other than line breaks are refused with 400. NUL is refused everywhere.
* PATCH .../status, POST .../create and POST .../issue answer the ConfirmationResponse of the input OpenAPI: `contractAgreementId`, `contractDefinitionId` and `status`. A Consumer-side record without a stored definition id answers the addressed one.
* Health answers `{status, groups}` only (D52).
* Background tasks keep the correlation id and the `traceparent` of the request that created them, so a connector notification continues the trace of that request (E7, Q7). Outgoing calls use plain HTTP/1.1.
* Consent assertions are read only for Provider-side records (SIMPL-31047 is a Provider story).
* `GET /agreements/{id}/file` answers `application/json`, or `text/plain` when asked (D54).
* Dates are UTC with `Z` and milliseconds (D55).

## Kafka message (D20, D51)

Topic `notifications`, key = contractNegotiationId, CloudEvents binary mode: headers `ce_id` (UUIDv7), `ce_source=contract-manager`, `ce_type=eu.simpl.contract.notification.email.v1`, `ce_specversion=1.0`, `ce_time`, `ce_correlationid`, `content-type=application/json`; body `{channel: EMAIL, to: [email], cc: [], subject, message}`. The recipient comes from `GET {PARTICIPANT_DIRECTORY_URL}/participants/{consumerId}`.
