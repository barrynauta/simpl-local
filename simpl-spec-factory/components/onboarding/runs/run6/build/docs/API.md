# API notes

## Contracts

The backend serves the published contracts unchanged, at fixed paths, as `application/yaml`:

| Path on the backend | Through the gateway | Contract |
|---|---|---|
| `/openapi/onboarding-v1.yaml` | `/onboardingManagementApi/openapi/onboarding-v1.yaml` | onboarding v1 (1.7.2), 42 operations under `/v1` |
| `/openapi/onboarding-tier1-v2.yaml` | same prefixes, with a token | tier1 v2 (2.2.2), under `/tier1/v2` |
| `/openapi/applicationinfo-v1.yaml` | same prefixes, with a token | applicationinfo v1 (`/v1/info/version`) |

The backend serves all three without a token. The gateway's route table (not changed, build profile) lets only the first one through without a token.

The behaviour follows the decisions (D36, D65): the published OpenAPI plus the story-backed corrections in `input/specs/api/CORRECTIONS.md`. Where a decision adds status codes (404, 409, 413, 415, 405), those are answered as decided even when the published file does not list them.

## Base paths

The tests and the UI reach the API only through the gateway on 8396:

- `/onboardingApplicantApi/...`: applicant operations, tokens of realm `onboarding`.
- `/onboardingManagementApi/...`: NOTARY and T2IAA_M operations, tokens of realm `authority`.
- `/identityApplicantApi/...`: the applicant's CSR upload and credential download, routed to the Identity Provider (D18, D78).

The gateway strips the prefix. The backend sees `/v1/...` and `/tier1/v2/...`.

## Authentication

The gateway validates the token (signature, issuer, audience, expiry) and the role per path. The backend decodes the claims only (E2, as upstream). Roles come from `client-roles`, falling back to `realm_access.roles`. An `idp` claim of `eidas` marks an eIDAS login. Without a usable token the backend answers 401, except on these public paths: `/openapi/*`, `/v1/info/version`, `GET /v1/participantTypes`. The gateway applies its own table in front of that.

## Errors (D4)

Every error is `application/problem+json`:

```json
{"type":"urn:problem-type:simpl:conflict","title":"Conflict","status":409,
 "detail":"Cannot delete onboarding request 3f... in status IN_REVIEW",
 "instance":"urn:uuid:...","traceId":"4bf92f3577b34da6a3ce929d0e0e4736"}
```

Types (the last segment of the URN): `badRequest` 400, `unauthorized` 401, `forbidden` 403, `notFound` 404, `conflict` 409, `payloadTooLarge` 413, `unprocessableEntity` 422, `mimeTypeNotSupported` 422, `internalServerError` 500, `serviceUnavailable` 503, `gatewayTimeout` 504. 405, 406 and 415 keep the Spring default body (D62). The UI reads the type by splitting the URN on ":" and has one test per type.

Order of checks (D5): body 400, then 404, then 409 or state, then 400 precondition. An APPLICANT gets 404 for objects that are not theirs (D6). An illegal status move answers 400 "Operation not permitted" (D7).

## Limits

| What | Limit | Answer beyond it |
|---|---|---|
| Document size | 1 B to 10 MiB | 413 |
| Page size | 1 to 100 (larger values are clamped) | 400 below 1 |
| Expiration timeframe | 0 to 1000 | 400 |
| Text fields | lengths of the contract; NUL characters refused | 400 |

## Background behaviour that shows in the API

- Submit answers 200 with status EVALUATING when rules exist. The evaluation runs after the commit, and the request moves on its own (D8).
- Expiry, stuck evaluation, retention and account deletion run as jobs. In the stack, one HOUR of a timeframe lasts 1 second (`ONBOARDING_EXPIRY_HOUR_LENGTH=PT1S`, decision E6).
- Status mails go through Apprise to Mailpit (read API on 8395).

## Health

Actuator on the API port (8080, published as 127.0.0.1:8397, one port per the build profile): `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness` and `/actuator/info`. Overall health is DOWN when the database is unreachable (D30). There is no metrics endpoint (D56).
