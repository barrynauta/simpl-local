# API notes

The contract is [../offboarding-be/openapi/offboarding-v1.yaml](../offboarding-be/openapi/offboarding-v1.yaml). The running service serves the same file. This page explains how the code applies it. Code: `offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/web/`.

## Operations

All paths are on port 8080. Every `/v1` call needs a bearer token with role `IATTR_M`, except `GET /v1/openapi.yaml`, which is open without a token (`SecurityConfig` permits it).

| Method and path | operationId | Success |
|---|---|---|
| `POST /v1/participants/{participantId}/offboardings` | offboardParticipant | 201, `Offboarding`, `Location` header |
| `GET /v1/participants/{participantId}/offboardings/{offboardingId}` | getOffboarding | 200, `Offboarding` |
| `POST /v1/participants/{participantId}/forcedOffboardingRequests` | createForcedOffboardingRequest | 201, `ForcedOffboardingRequest` |
| `GET /v1/participants/{participantId}/forcedOffboardingRequests?states=...` | listForcedOffboardingRequests | 200, list |
| `POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation` | confirmForcedOffboardingRequest | 201, the forced `Offboarding`, `Location` header |
| `POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation` | cancelForcedOffboardingRequest | 200, the cancelled request |
| `GET /v1/openapi.yaml` | (the contract) | 200, `application/yaml` |

The routes and the `Allow` value per path are in `Routes.java`. The exact success codes and bodies are those of the OpenAPI file; check it before relying on the table.

POST bodies are JSON objects with one member `reason`: a string of 20 to 2000 characters, not only spaces. Unknown members, duplicate keys and invalid UTF-8 are refused with 400.

## Order of the request checks

The checks run in a fixed order (D153, D120, D142, D143). The first one that fails decides the answer:

| Order | Status | Problem type | Where |
|---|---|---|---|
| 1 | 401 | authenticationRequired | `config/SecurityConfig.java`: no token, bad signature, wrong issuer or audience, expired |
| 2 | 403 | accessDenied | `config/SecurityConfig.java`: no role `IATTR_M` |
| 3 | 404 | resourceNotFound | `ApiGateFilter`: path matches no route |
| 4 | 405 | methodNotAllowed | `ApiGateFilter`: method not declared; the answer carries `Allow` (for example `GET, POST`) |
| 5 | 406 | notAcceptable | `ApiGateFilter`: `Accept` allows neither `application/json` nor `application/problem+json` (or `application/yaml` for the contract) |
| 6 | 415 | unsupportedMediaType | `ApiGateFilter`: a body that is not `application/json` |
| 7 | 413 | payloadTooLarge | `ApiGateFilter`: body over 16 KiB (16384 bytes), by `Content-Length` or while reading |
| 8 | 400 | invalidInput | `ApiGateFilter`, `QueryCheck`: path ids not UUIDs, a query string that cannot be parsed, `states` values not allowed, body rules above |

After these checks the service applies its business rules:

| Status | Problem type | When |
|---|---|---|
| 404 | resourceNotFound | The participant, attempt or forced request does not exist |
| 409 | invalidState | The participant or request is not in a state that allows the operation (for example already OFFBOARDED, or the authority itself) |
| 409 | resourceInUse | Another off-boarding of the participant runs, or a forced request is already pending |
| 409 | sameOperator | The operator who requested a forced off-boarding tries to confirm it |
| 500 | internalError | An unexpected error; no detail leaks |
| 503 | dependencyUnavailable | The Identity Provider or the store cannot be reached before anything changed |

## Problem types

Every error body is `application/problem+json` with `type`, `title`, `status`, `detail` and `instance`. The type is a URN with prefix `urn:problem-type:simpl:offboarding:` (`ProblemType.java`):

| URN | Title | Status |
|---|---|---|
| `urn:problem-type:simpl:offboarding:invalidInput` | Invalid input | 400 |
| `urn:problem-type:simpl:offboarding:authenticationRequired` | Authentication required | 401 |
| `urn:problem-type:simpl:offboarding:accessDenied` | Access denied | 403 |
| `urn:problem-type:simpl:offboarding:resourceNotFound` | Resource not found | 404 |
| `urn:problem-type:simpl:offboarding:methodNotAllowed` | Method not allowed | 405 |
| `urn:problem-type:simpl:offboarding:notAcceptable` | Not acceptable | 406 |
| `urn:problem-type:simpl:offboarding:invalidState` | Invalid state | 409 |
| `urn:problem-type:simpl:offboarding:resourceInUse` | Resource in use | 409 |
| `urn:problem-type:simpl:offboarding:sameOperator` | Same operator | 409 |
| `urn:problem-type:simpl:offboarding:payloadTooLarge` | Payload too large | 413 |
| `urn:problem-type:simpl:offboarding:unsupportedMediaType` | Unsupported media type | 415 |
| `urn:problem-type:simpl:offboarding:internalError` | Internal error | 500 |
| `urn:problem-type:simpl:offboarding:dependencyUnavailable` | Dependency unavailable | 503 |

The UI maps each type to one decided text (`offboarding-fe/src/app/problem.ts`). An unknown type gets the "unexpected answer" text.

## Correlation

A caller may send `X-Correlation-Id` and `traceparent`. The service keeps them, or creates them, puts them in every log line, passes them to the neighbours and stores them with the outbox row, so the Kafka message carries them too.

## Tests

`GateTest` checks the order (404 and 405 with `Allow`, 406 before body checks, 415 before 413 before 400), the reason rules, the path and `states` rules, query parsing and the URN form. `smoke.sh` checks 401 and 403 against the running stack.
