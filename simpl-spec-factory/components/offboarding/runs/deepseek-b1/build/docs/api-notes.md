# API notes

The service serves its API on port 8080 under base path `/v1`, and its management API on port 8081
with base path `/` (D106/E106). The OpenAPI description is `src/main/resources/openapi/offboarding-v1.yaml`
inside `offboarding-be`; the served copy is available at `/v3/api-docs`, with Swagger UI at
`/swagger-ui.html`. The spec's `info.version` carries a major and a minor.

## Operations

| Operation | Path | Roles |
|---|---|---|
| `offboardParticipant` | `POST /v1/participants/{participantId}/offboardings` | IATTR_M |
| `getOffboarding` | `GET /v1/participants/{participantId}/offboardings/{offboardingId}` | IATTR_M |
| `createForcedOffboardingRequest` | `POST /v1/participants/{participantId}/forcedOffboardingRequests` | IATTR_M |
| `listForcedOffboardingRequests` | `GET /v1/participants/{participantId}/forcedOffboardingRequests` | IATTR_M |
| `confirmForcedOffboardingRequest` | `POST .../forcedOffboardingRequests/{requestId}/confirmation` | IATTR_M |
| `cancelForcedOffboardingRequest` | `POST .../forcedOffboardingRequests/{requestId}/cancellation` | IATTR_M |

`offboardParticipant` and `confirmForcedOffboardingRequest` answer `201` with the recorded attempt
and a `Location` header holding the path without scheme and host (D137). `getOffboarding` and the
forced request reads answer `200`. `cancelForcedOffboardingRequest` answers `200`.

## Check order (D153)

A request is judged in this order, and a 5xx never answers a malformed request:

1. token (401), 2. role (403), 3. path exists (404), 4. method declared (405 with `Allow`),
5. Content-Type of a body (415), 6. size (413), 7. path, query and body (400).

Only then the operation runs: the participant read (404 or 409 invalidState), the lock (409
resourceInUse), the checks, and the state transitions.

## Problem types

Errors use RFC 9457 `application/problem+json` with exactly `type`, `title`, `status`, `detail`
and `instance`. `type` is `urn:problem-type:simpl:offboarding:` plus one of 13 types; `instance`
is `urn:uuid:` plus a random UUID. The full set (`ProblemType`):

`invalidInput`, `authenticationRequired`, `accessDenied`, `resourceNotFound`, `notAcceptable`,
`methodNotAllowed`, `invalidState`, `resourceInUse`, `sameOperator`, `payloadTooLarge`,
`unsupportedMediaType`, `internalError`, `dependencyUnavailable`.

`methodNotAllowed` carries an `Allow` header listing the declared methods (D142). Query parameters
an operation does not declare are ignored; a query string that cannot be parsed or a declared
parameter with a bad value answers 400 (D143).

## Roles and tokens

Only role IATTR_M may off-board. The role is accepted from `realm_access.roles` or from
`resource_access.offboarding-be.roles` (D154). The operator token is validated with zero clock skew
on `exp` and `nbf` (D122). Neighbour calls use service tokens: `participant:read` for the
participant read, `participant:offboard` for the status change, `resourceDescription:read` for the
Catalogue, `user:disable` for Users and Roles, `tier1Users:read` for Onboarding. The suspension and
revocation calls keep the operator as subject through OAuth 2.0 token exchange.

## Tracing and correlation

The service follows W3C trace context (D139): it accepts `traceparent`, starts a trace when there
is none, and sends `traceparent` on every neighbour and agent call and as a Kafka header. It takes
`X-Correlation-Id` from the caller when it is 1 to 64 characters of letters, digits and hyphens,
otherwise generates a UUID, and returns it in the response header (D127).

## Metrics

The management port exposes `offboarding_refused_requests_total` with labels `operation` and
`status`, plus per-operation request rate, error and duration metrics (D144). All metrics are
registered at 0 at startup.

## Limits

Request body at most 16 KiB (413 beyond). The `reason` on an off-boarding or a forced request is
20 to 2000 characters and not only spaces. At most one pending forced request per participant. At
most 20 agents are asked per attempt, in the order the Identity Provider answer gives them (D145).
