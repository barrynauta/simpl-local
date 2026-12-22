# API notes

The contract is [dome-bridge-v1.yaml](../backend/openapi/dome-bridge-v1.yaml). These notes say what it does not.

## Order of checks (D23, D42)

A request with several problems gets the first of these: 401 token, 403 role, 413 size, 415 media type, 406 `Accept`, 400 content, 404 not found, 428 `If-Match` missing, 412 `If-Match` differs, 409 state, 422 meaning, 502 or 503 another system.

A method the contract does not have gives 405 with an `Allow` header. The check of the token comes first there too.

## Versions

The discovery configuration and the onboarding have an `ETag`. Send it back in `If-Match`. Only the exact value works: `*` and weak tags give 412. The version of an onboarding goes on after a new request; a discovery configuration starts again at 1.

## Orders for offerings

Publish, align and withdraw answer 202 at once. Read the result with `GET /offerings/{aiServiceId}`. The Bridge tries a technical error again after each retry delay. It does not try again after a rejection by DOME. A `FAILED` record tells why in `failureReason`; a new order starts a new attempt.

`attempts` counts the tries of the last order. A try that the open circuit stopped does not count.

## Limits (D27)

| What | Limit | Answer |
|---|---|---|
| Request body | 1 MB | 413 |
| `description` of an offering | 100 properties, 64 KB | 400 |
| `aiServiceId` | 200 characters of `A-Z a-z 0-9 . _ ~ -` | 400 |
| Filters of a search | 20, each value 500 characters | 400 |
| Page times size | 10000 | 400 |
| Answer of DOME | see D10 | 502 |

A text with a null character or half a surrogate pair gives 400: the store cannot hold it.

## Problems

Each problem has `type`, `title`, `status` and `correlationId`; a 400 or 422 about fields also has `invalidParams`. The `correlationId` is the trace id of the `traceparent` header, or a new one. Every log line of the request has it too.
