# API notes

## Where the contracts are served

| Document | Path (no credentials) | Source file |
|---|---|---|
| Contract Manager OpenAPI 2.0.0 | `GET /contract/v1/openapi.yaml` | `backend/contract-manager/src/main/resources/api/openapi.yaml` |
| Contract Manager AsyncAPI 3.0 | `GET /contract/v1/asyncapi.yaml` | `backend/contract-manager/src/main/resources/api/asyncapi.yaml` |
| Contract UI backend OpenAPI 2.0.0 | `GET /contract-ui/v1/openapi.yaml` | `backend/contract-ui/src/main/resources/api/openapi.yaml` |

The files start from the published `openapi3-v1.yaml` of each service and carry every change below. Both keep the `/v1` base path with `info.version` 2.0.0 (D49).

## Changes on both services

- Errors are RFC 9457 `application/problem+json` with `type` `urn:problem-type:simpl:<name>`, `title`, `status`, `detail`, `instance` (a relative URI reference), `correlationId`, and `errors[{field, message}]` on 400 (D27, D57).
- Every operation lists 406 and 415 where a body is taken (D29); 413 for JSON bodies over 2 MiB (D31, D36).
- Check order 401, 405, 406, 415, 413, 400, 403, 404, 409 (D28). 405 answers carry `Allow`.
- Unknown body fields and unknown or repeated query parameters answer 400, except the VC body of `PUT /verifications` (D36).
- `contractNegotiationId` and `contractDefinitionId` path parameters use `^[A-Za-z0-9:-]{1,128}$` (D36, D57).
- `X-Correlation-Id` request and response header on every operation (E7).
- Every date field is `format: date-time`, UTC with `Z` (D55).
- `GET /health` has `security: []` and answers only `status` and `groups`; 503 when DOWN (D52).
- New security scheme `BearerAuth` (OpenID Connect, Keycloak realm `simpl`, roles CONTRACT_READ and CONTRACT_WRITE) (D26, D36(11)).
- Each operation names its caller in its description and in `x-caller` (D50).

## Contract Manager

1. `POST /agreements/{contractNegotiationId}/search`: `consumerId` and `assetId` required; answer gains required `activeContractFound`, the ids become optional; registers an INITIATED record (D11, D36(1)).
2. `POST .../create`: requires `contractNegotiationId`, `assetId`, `providerId`, `consumerId`, `humanReadable`, `hash`; new optional `resourceName`, `providerName`, `consumerName`; new 409 (D12, D38, D36(2)).
3. `POST .../issue`: body optional and never used for signing; 201 with status FINALIZING; new 404, 409, 415 (D18, D40, D53, D36(3), D57).
4. `PATCH .../status`: new 404, 409, 415; FINALIZED moves a signed Provider record to FINALIZED and ACTIVE (D40, D36(4)).
5. `GET /agreements/{contractAgreementId}`: gains `lifecycleStatus` (D22, D36(5)).
6. `GET .../file`: 404 until a signed usage contract exists; `application/json` by default, `text/plain` on request (D19, D54, D36(6)).
7. `PUT /verifications/{contractNegotiationId}`: new 404 and 409 (D16, D36(7)).
8. `POST /contractOffers/{contractNegotiationId}`: new 400 (hash mismatch, HTML outside the allow list, humanReadable over 1 MiB, status other than CREATED), 409, 415; new optional fields; hash pattern `^[0-9a-f]{64}$` (D12, D30, D36(8)).
9. `PATCH /contractOffers/{contractNegotiationId}/{operation}`: new 404 and 409 (D14, D42, D36(9)).
10. `PUT /contractOffers/{contractNegotiationId}/update`: removed; a PUT on the path answers 405 (D37).
11. `POST /agreements/search`: query `page` and `size`, paged answer `{items, page, size, totalItems}`, active Provider-side usage contracts only, sorted by `contractAgreementId` (D46).
12. New operations: `GET /usageContracts`, `GET /usageContracts/{contractNegotiationId}`, `POST /usageContracts/{contractNegotiationId}/actions`, `POST /usageContracts/{contractNegotiationId}/lifecycleMessages` (with required `senderId` and 403, D44), `GET /reporting/contractStatistics`, `POST /contractClauseDocuments` (D21 to D25, D36(11)).
13. API keys: each key reaches only its caller's operations, 403 otherwise (D50).
14. Rejection reasons gain EXISTING_USAGE_CONTRACT and ESTABLISHMENT_TIMEOUT; connector notification types gain USAGE_CONTRACT_OFFER_SIGNED, USAGE_CONTRACT_CONFIRMED and VALIDATION_FAILED (D39, D40, D41, D47). The connector notifications are calls the Contract Manager makes, so they are not in its OpenAPI; their shape is in `docs/architecture.md`.
15. New `asyncapi.yaml` for the EmailNotification CloudEvent on topic `notifications` (D20, D51). The flow.puml Kafka request and response events are retired.

## Contract UI backend

1. `GET /contractOffers`, `GET` and `PATCH /contractOffers/{contractNegotiationId}...`: bearer token with roles instead of the API key (D36(12)).
2. `GET /contractOffers`: answer `{items, page, size, totalItems}` with `page` and `size` (max 100) (D36(13)).
3. `ContractOffer` answers: `contractNegotiationId`, `humanReadable`, `hash`, `status`, `createdDate`, `lastUpdatedDate`; no `contractData`, `humanReadableData`, `hashData` (D9, D36(14)).
4. `POST /contractOffers/{contractNegotiationId}`: new 400, 409, 415; hash pattern `^[0-9a-f]{64}$` (D36(15)); 201 body is `{offerUrl}` with the front end page (D56).
5. `PATCH .../{operation}`: 200 body is `{contractNegotiationId, status}` (D54, overriding D36(16)).

## Deviation kept in the files

Participant ids (`providerId`, `consumerId`, `senderId`) allow a dot: `^[A-Za-z0-9:.-]{1,128}$`. The decided pattern has no dot, but the decided test ids are `did:web:` ids with dots (D44, E9). See `DEVIATIONS.md`.
