# API notes

The decided contracts are `api/contract-manager-openapi.yaml`, `api/contract-ui-openapi.yaml` (both info.version 2.0.0, D49) and `api/contract-manager-asyncapi.yaml` (D51). `api/build_openapi.py` derives them from the published files by applying D36, D50, D54, D55 and D57; differences from the published files are expected by those decisions.

## Common behaviour (both services)

* Errors: RFC 9457 `application/problem+json`, `type` = `urn:problem-type:simpl:<code>` (badRequest, unauthorized, forbidden, notFound, methodNotAllowed, notAcceptable, conflict, payloadTooLarge, unsupportedMediaType, internalServerError, serviceUnavailable), fixed `detail` per type, relative `instance`, `correlationId`, `errors[{field, message}]` for 400.
* Order of checks (D28): credentials (401), method declared (405 with Allow), Accept (406), Content-Type (415), size (413), unknown query parameter (400), key scope or role (403), then body validation in the operation (400), object (404), state (409). Known gap: body validation runs after 403, not before it as D28 orders.
* Unknown JSON body fields are refused with 400, except in the verifiable credential of `PUT /verifications/{id}` (open object).
* Ids: `contractNegotiationId`, `contractDefinitionId` match `^[A-Za-z0-9:-]{1,128}$`; `contractAgreementId` in paths is a UUID; participant ids (`providerId`, `consumerId`, `senderId`) match `^[A-Za-z0-9:._%-]{1,128}$` because DIDs contain dots (see DEVIATIONS.md).
* `X-Correlation-Id`: kept when it matches `^[A-Za-z0-9-]{1,64}$`, otherwise replaced; always returned.
* Dates are UTC RFC 3339 with milliseconds (D55).
* Store unavailable or a transaction failure: 500 with detail "The data store is not available. Please try again later." (D27).
* A failing neighbour: 500 with a detail naming the failing service type, never its URL or exception (D27, D32). Wallet failures use the texts of SIMPL-19927.

## Contract Manager callers (D50)

| Caller | Credential | Operations |
|---|---|---|
| Connector | `X-Api-Key` CM_API_KEY_CONNECTOR | agreements search (single and billing), agreement, file, create, issue, status, verifications, offer receipt, lifecycle messages |
| Contract UI backend | CM_API_KEY_UI_BACKEND | `PATCH /contractOffers/{id}/{accept|reject}` |
| Monitoring | CM_API_KEY_MONITORING | `GET /reporting/contractStatistics` |
| Users | Bearer (Keycloak) CONTRACT_READ / CONTRACT_WRITE | `GET /usageContracts`, `GET /usageContracts/{id}` (read); `POST /usageContracts/{id}/actions`, `POST /contractClauseDocuments` (write) |

A valid key outside its operations answers 403 (D50), and so does a valid token without the role (D26). A credential of the wrong kind counts as missing and answers 401: a bearer token on a key operation, an API key on a user operation (D26). 403 comes after the 406, 415, 413 and query checks (D28).

## Notable operation behaviour

* `POST /agreements/{contractNegotiationId}/search`: answers `{activeContractFound}` plus the ids of the active usage contract; creates an INITIATED record and notifies the connector (D11).
* `POST .../create`: requires humanReadable (HTML of the D30 allow list, at most 1 MiB) and hash = SHA-256 of humanReadable (D38); 409 when the negotiation or the agreement already exists.
* `PUT /verifications/{id}`: 200 at once, validation runs after the commit (D16); duplicates while a validation runs answer 409 and log DUPLICATE_OR_REPLAYED_SUBMISSION.
* `PATCH /contractOffers/{id}/accept`: issue, sign, store in the wallet, call the connector, then commit (D18, D42); any failure leaves the offer CREATED.
* `GET .../file`: the Provider's signed VC as `application/json`, or `text/plain` on request (D54).
* `PUT /contractOffers/{id}/update`: not built, 405 (D37).
* `POST /usageContracts/{id}/actions`: the counter-party is told first (through the connector); only then is the local state changed (D7). `reason` is required except for ACCEPT_REVOCATION and REACTIVATE (D22).
* `POST /usageContracts/{id}/lifecycleMessages`: `senderId` must be the counter-party and the action must be one the counter-party may take, else 403 (D44); a repeated `messageId` answers 200 without change (D43).

## Contract UI backend

* `POST /contractOffers/{id}` (UI_API_KEY): 201 `{offerUrl}` (D56).
* `GET /contractOffers` and `GET /contractOffers/{id}`: CONTRACT_READ or CONTRACT_WRITE; the list is paged `{items, page, size, totalItems}`.
* `PATCH /contractOffers/{id}/{ACCEPTED|REJECTED}`: CONTRACT_WRITE; the Contract Manager decides first; 200 `{contractNegotiationId, status}` (D54).

## Events (AsyncAPI)

One message: the e-mail notification of a Provider-side rejection to topic `notifications` with CloudEvents binary headers (`ce_id` UUIDv7, `ce_source` contract-manager, `ce_type` eu.simpl.contract.notification.email.v1, `ce_specversion` 1.0, `ce_time`, `ce_correlationid`). Connector notifications are HTTP calls to `POST {connector}/notifications/{contractNegotiationId}`.
