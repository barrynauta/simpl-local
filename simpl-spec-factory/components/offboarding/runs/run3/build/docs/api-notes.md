# API notes

The contract is `offboarding-v1.yaml`. The running service serves a copy at `GET /v1/openapi.yaml` (no token needed).

## Operations (port 8080, base path /v1)

| Method and path | operationId |
|---|---|
| POST `/participants/{participantId}/offboardings` | offboardParticipant |
| GET `/participants/{participantId}/offboardings/{offboardingId}` | getOffboarding |
| POST `/participants/{participantId}/forcedOffboardingRequests` | createForcedOffboardingRequest |
| GET `/participants/{participantId}/forcedOffboardingRequests?states=` | listForcedOffboardingRequests |
| POST `/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation` | confirmForcedOffboardingRequest |
| POST `/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation` | cancelForcedOffboardingRequest |

Every operation needs a bearer token of the `simpl` realm with audience `offboarding-be` and role IATTR_M (realm role or client role of offboarding-be, E114). Token expiry has no clock skew (D122).

A successful offboardParticipant answers 201 with a `Location` header. The header holds the path only: `/v1/participants/{pid}/offboardings/{id}`.

## Correlation id

A valid `X-Correlation-Id` from the caller is kept, otherwise a new one is made. It is echoed in the answer, written in every log line and sent on every outbound call and on the Kafka message (D127).

## Order of request checks

1. Token missing or invalid: 401. Valid token without IATTR_M: 403.
2. Path not in the contract: 404. Method not declared for the path: 405 with an `Allow` header. This filter runs after the security chain.
3. `Accept` that excludes `application/json` and `application/problem+json`: 406.
4. Body checks (D120): wrong or missing `Content-Type` 415, then size over 16 KiB 413, then no body or invalid JSON or invalid fields 400.
5. Business checks: 404 unknown participant, 409 `invalidState`, 409 `resourceInUse` (another attempt holds the lock), 409 `sameOperator` (four eyes). For confirm, reads come before the Accept and same-operator checks (D121).
6. A neighbour or the store that cannot be reached: 503 `dependencyUnavailable`.

## Problem types

Bodies are `application/problem+json` in the D4 form. The `type` is a URN with the prefix `urn:problem-type:simpl:offboarding:`.

| Code | Status |
|---|---|
| invalidInput | 400 |
| authenticationRequired | 401 |
| accessDenied | 403 |
| resourceNotFound | 404 |
| methodNotAllowed | 405 |
| notAcceptable | 406 |
| invalidState | 409 |
| resourceInUse | 409 |
| sameOperator | 409 |
| payloadTooLarge | 413 |
| unsupportedMediaType | 415 |
| internalError | 500 |
| dependencyUnavailable | 503 |

The UI has one test per problem type (`ui/tests`).

## Management port (8081)

| Path | Content |
|---|---|
| `/health/liveness` | Process is up. |
| `/health/readiness` | Store reachable. |
| `/metrics` | Prometheus text. |
| `/test/clock` | Test clock (E117). Only when `OFFBOARDING_TEST_CLOCK=true`. |

## Known edge

Tomcat answers a malformed URL (for example `%ZZ`) with a plain 400 page before the application sees it. It is not a 5xx. See DEVIATIONS.md.
