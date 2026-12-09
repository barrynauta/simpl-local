# API

The contract is `input/specs/api/offboarding-be/offboarding-v1.yaml` (a copy is packed into the jar and served at `GET /v1/openapi.yaml`, media type `application/yaml`, no token needed). The service does not change it. Base URL in the stack: `http://localhost:8486/v1`. TLS is terminated outside the component in this build (E106).

## Endpoints

| Operation | Method and path | Success | Needs |
|---|---|---|---|
| offboardParticipant | `POST /v1/participants/{participantId}/offboardings` | 201 with the attempt, `Location` header (a path) | role IATTR_M, JSON body with `reason` (20 to 2000 characters) |
| getOffboarding | `GET /v1/participants/{participantId}/offboardings/{offboardingId}` | 200 | role IATTR_M |
| createForcedOffboardingRequest | `POST /v1/participants/{participantId}/forcedOffboardingRequests` | 201 | role IATTR_M, JSON body with `reason` |
| listForcedOffboardingRequests | `GET /v1/participants/{participantId}/forcedOffboardingRequests?states=` | 200 | role IATTR_M, query `states` (repeatable, PENDING, CONFIRMED, CANCELLED, EXPIRED) |
| confirmForcedOffboardingRequest | `POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation` | 201 with the attempt | role IATTR_M, a second operator, no body |
| cancelForcedOffboardingRequest | `POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation` | 200 | role IATTR_M, no body |
| OpenAPI | `GET /v1/openapi.yaml` | 200 | nothing |

There is no `GET` on the collection path `/offboardings`: it answers 405 (see DEVIATIONS.md).

A refused off-boarding that stopped on checks is still a recorded attempt: it answers 201 with result STOPPED, and the failed or impossible checks are in `checks`.

Results: COMPLETED, STOPPED, INTERRUPTED, FORCED. Check outcomes: PASSED, FAILED, NOT_POSSIBLE, NOT_APPLICABLE; `activeCount` only with FAILED.

## Order of checks (D153)

A request is judged in this order. The first failing step answers.

1. Token: 401 `authenticationRequired` (missing, expired with zero skew, bad signature, wrong issuer or audience).
2. Role: 403 `accessDenied` (no IATTR_M, in realm roles or as a client role of offboarding-be).
3. Path exists: 404 `resourceNotFound` for an unknown path.
4. Method declared for the path: 405 `methodNotAllowed` with an `Allow` header. This holds for every other method, including TRACE, OPTIONS, QUERY and PROPFIND (D142).
5. Content-Type of a body: 415 `unsupportedMediaType` (D120).
6. Size: 413 `payloadTooLarge` above 16 KiB.
7. Accept: 406 `notAcceptable` (placed after 413, see DEVIATIONS.md).
8. Path parameters, query and body: 400 `invalidInput` (D143). No body on an operation that needs one is 400. An unparseable query string is 400. Undeclared query parameters are ignored.
9. The operation: 404 for an unknown participant or attempt, 409 for a state conflict, 503 when a dependency is down.

A 5xx never answers a malformed request. A store error during an attempt answers 503 `dependencyUnavailable`.

## Conflicts (409)

| Type | When |
|---|---|
| invalidState | Participant is OFFBOARDED or is the governance authority (nothing is called or written, D148); a forced request is not pending; the latest attempt cannot be forced. |
| resourceInUse | The participant lock is held by another attempt, or a forced request is already pending. |
| sameOperator | The confirming operator is the one who requested (invalidState is judged first). |

## Problem format

Errors use RFC 9457 `application/problem+json` with exactly five members:

```json
{
  "type": "urn:problem-type:simpl:offboarding:accessDenied",
  "title": "Access denied",
  "status": 403,
  "detail": "Operation not permitted",
  "instance": "urn:uuid:7c0f2f0e-4a6d-4a43-9b8f-5d7d1d0d7a11"
}
```

The type prefix is `urn:problem-type:simpl:offboarding:`. The suffixes are: invalidInput (400), authenticationRequired (401), accessDenied (403), resourceNotFound (404), methodNotAllowed (405), notAcceptable (406), invalidState (409), resourceInUse (409), sameOperator (409), payloadTooLarge (413), unsupportedMediaType (415), internalError (500), dependencyUnavailable (503). The `detail` is cut at 1000 characters.

## Headers

- `X-Correlation-Id`: taken from the caller when it is 1 to 64 letters, digits or hyphens, else a UUID is generated (D127). It is returned in the response, sent to every neighbour and agent, set as Kafka header `correlationId`, and put in every log line.
- `traceparent`: accepted, continued and sent on every neighbour and agent call and as a Kafka header (D139).
- `Location`: a path, for example `/v1/participants/{id}/offboardings/{offboardingId}` (D137).
- `Allow`: on every 405.

## Refusals are counted

Every refused call raises `offboarding_refused_requests_total` with tags `operation`, `status` and `reason` (D144) and writes one structured log line with the user id.
