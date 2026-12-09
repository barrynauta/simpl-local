# API notes

The contract is the published OpenAPI (`input/specs/api/onboarding-be/`) plus `specs/api/CORRECTIONS.md`; the
decisions win where they differ (D65). This file lists how the build reads the contract where it leaves room.

## Where the contract is served

| File | URL on the backend | Through the gateway |
|---|---|---|
| onboarding-v1.yaml | `/v1/openapi/onboarding-v1.yaml` | `http://localhost:8396/onboardingManagementApi/v1/openapi/onboarding-v1.yaml` (authenticated) |
| onboarding-tier1-v2.yaml | `/v1/openapi/onboarding-tier1-v2.yaml` | same prefix |
| applicationinfo-v1.yaml | `/v1/openapi/applicationinfo-v1.yaml` | same prefix |

The files are static copies of the published contract, served as `application/yaml`. The fixed path does not depend on code generation.

## Base paths and prefixes

- Backend: `/v1/**` (contract) and `/tier1/v2/**` (tier 1 operations: POST `/tier1/v2/onboardingRequests`, GET and DELETE `/tier1/v2/user`), plus `/v1/info/version`.
- Gateway: `/onboardingApplicantApi/**` for realm onboarding and `/onboardingManagementApi/**` for realm authority. The gateway strips the prefix. The role per method and path is the gateway's route table (`iaa/gateway.yml`), not the backend's.
- Actuator: `/actuator/health/liveness` and `/actuator/health/readiness`, only on 127.0.0.1:8397.

## Operations (onboarding-v1)

| Path | Methods |
|---|---|
| /participantTypes | GET |
| /onboardingStatus, /onboardingStatus/{id} | GET; PATCH (label) |
| /mimeTypes, /mimeTypes/{id}, /mimeTypes/supported | GET POST; GET PUT DELETE; GET |
| /eidasAttributes | GET (403 "eIDAS Login feature disabled" when the switch is off, D68) |
| /onboardingProcedureTemplates, /{id}, /{id}/identityAttributes | GET POST; GET PUT DELETE; GET PUT |
| /onboardingProcedureTemplates/{id}/validationRules, /{ruleId} | GET PUT (bulk replace, D52) POST; GET PUT DELETE |
| /onboardingRequests, /{id} | GET (search); GET PATCH DELETE |
| /onboardingRequests/{id}/submit, approve, reject, requestRevision, evaluateFaultRules, comments | POST |
| /onboardingRequests/{id}/documents, /{docId}, /{docId}/eidasAttributes | POST (additional document) PATCH (upload); GET DELETE; GET POST |
| /onboardingRequests/{id}/identityAttributes | GET PUT |
| /user/onboardingData | GET |

## Errors

- Every 4xx and 5xx is `application/problem+json` with `type`, `title`, `status`, `detail`, `instance`, and `traceId` when a trace is active (D4).
- `type` is `urn:problem-type:simpl:<name>`. A client takes the name as the last segment after ':'. Names: badRequest 400, unauthorized 401, forbidden 403, notFound 404, conflict 409, payloadTooLarge 413, unsupportedMediaType 415, unprocessableEntity 422, internalServerError 500, badGateway 502, serviceUnavailable 503, gatewayTimeout 504.
- 405 and 406 come from Spring without a custom type (D62). An undeclared method on a declared path answers 405 with `Allow`.
- Messages quoted by the stories go in `detail`; for the two SIMPL-20249 messages the text is also in `title`.
- 500 never carries exception text. A malformed query string (for example a part without a name) answers 400.
- The UI maps each name to a fixed text and shows `detail` when present (one Playwright test per name in `ui/e2e/errors.spec.ts`).

## Media types

- Requests with a body: `application/json`.
- Answers: `application/json`, or `application/problem+json` for errors. A client that sends only `Accept: application/problem+json` (the generated UI client does this for bodiless operations such as DELETE) gets the normal answer; before this fix such calls got 406.
- Documents travel as base64 in JSON (`content`), up to `ONBOARDING_MAX_DOCUMENT_BYTES` (413 above it).

## Paging and sorting

- `page` from 0, `size` from 1 to 100; a larger size is capped at 100 (page size kept at 100 as upstream). A page beyond the data answers an empty page, also for very large page numbers (offset guard).
- `sort=field,ASC|DESC`, repeatable. Unknown sort fields answer 400.
- Request search filters: `status` (comma list), `organization` (contains, case-insensitive), `email` (applicant or contact e-mail, exact, case-insensitive), and from/to ranges for creation, update and last status update timestamps (ISO 8601; date-only and `yyyy-MM-dd HH:mm:ss+00:00` also accepted).

## Behaviour choices where the contract is open

- Duplicate organisation name on create: 409 with the SIMPL text; the check is case-insensitive, trims spaces and ignores REJECTED requests.
- Content of an upload that does not match the slot's MIME type: 400 (Tika detection; specialised types and textual content for textual types are accepted).
- Unknown MIME type on POST `/mimeTypes`: 422; on PUT: 400; a duplicate: 409; delete of a type in use: 409.
- Expiration timeframe 0 means no expiry.
- `credentialId` on PATCH: base58 of exactly 48 bytes, only on APPROVED requests (409 otherwise).
- A stranger reading another applicant's request gets 404 (D6); a NOTARY who is not the owner gets 403 on owner-only operations.
- `evaluateFaultRules` outside IN_REVIEW or without FAULT executions: 400.
- Comments: the owner in IN_PROGRESS, a NOTARY in IN_REVIEW; otherwise 409.

## Gateway behaviour seen in this stack

- TRACE answers 400 at the gateway (the backend answers 405). Fuzzing through the gateway reports this as the only failure (25 cases).
- The gateway caches the backend's address. `stack.sh up` restarts the gateway when the backend was recreated after it.
- CORS: the gateway allows only `http://localhost:4633`; other origins get 403 on preflight.
