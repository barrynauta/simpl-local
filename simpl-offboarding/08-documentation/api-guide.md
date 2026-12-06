# API guide: Offboarding API v1

Source: the build serves no OpenAPI document (`/v3/api-docs`, `/v1/openapi.yaml`, `/v1/openapi.json` and similar answer 404). The build states that it implements the decided contract `specs/api/offboarding-be/offboarding-v1.yaml` (version 1.0.0-draft) without change, so this guide is generated from that file and checked against the running build. Answers marked "live" were taken from the stack on 5 Dec 2026; the others are the contract's examples.

Contents:

1. [Basics](#1-basics)
2. [offboardParticipant](#2-offboardparticipant)
3. [getOffboarding](#3-getoffboarding)
4. [createForcedOffboardingRequest](#4-createforcedoffboardingrequest)
5. [listForcedOffboardingRequests](#5-listforcedoffboardingrequests)
6. [confirmForcedOffboardingRequest](#6-confirmforcedoffboardingrequest)
7. [cancelForcedOffboardingRequest](#7-cancelforcedoffboardingrequest)
8. [Error answers](#8-error-answers)
9. [The e-mail message](#9-the-e-mail-message)
10. [Known limits of the API](#10-known-limits-of-the-api)

## 1. Basics

**Base URL.** `http://localhost:8486/v1` in the test stack. The contract's server entry (`https://localhost:8090/v1`) is not the address of this build.

**Authentication.** Every operation needs a bearer access token of the realm `simpl` with issuer `http://localhost:8483/realms/simpl` and audience `offboarding-be`. Every operation needs role IATTR_M. In the test stack you get a token with the password grant of the public test client:

```
curl -s -d grant_type=password -d client_id=offboarding-tests \
  -d username=operator1 -d password=<password> \
  http://localhost:8483/realms/simpl/protocol/openid-connect/token
```

Tokens live 900 seconds. The contract names the authorization code flow (`oauth2AuthCode`); the UI uses it through the client `offboarding-ui`.

**Media types.** Send bodies as `application/json`. Answers are `application/json`, and errors `application/problem+json`. The `Accept` header must allow one of the two.

**Order of checks in the build.** 401, 403, 413 (body over 16 KiB), 415 (create operations only), 406, 400, 404, 409, then 5xx. The contract lists 415 before 413 for offboardParticipant (DOC-CHECK.md, difference X6).

**Ids.** All path ids are UUIDs. `requestedBy`, `confirmedBy` and `cancelledBy` are token subjects.

**Location headers** are absolute paths, for example `/v1/participants/{participantId}/offboardings/{offboardingId}`.

**Operations at a glance.**

| Operation | Method and path | Role | Success |
|---|---|---|---|
| offboardParticipant | `POST /participants/{participantId}/offboardings` | IATTR_M | 201 |
| getOffboarding | `GET /participants/{participantId}/offboardings/{offboardingId}` | IATTR_M | 200 |
| createForcedOffboardingRequest | `POST /participants/{participantId}/forcedOffboardingRequests` | IATTR_M | 201 |
| listForcedOffboardingRequests | `GET /participants/{participantId}/forcedOffboardingRequests` | IATTR_M | 200 |
| confirmForcedOffboardingRequest | `POST /participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation` | IATTR_M, not the requester | 201 |
| cancelForcedOffboardingRequest | `POST /participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation` | IATTR_M | 200 |

## 2. offboardParticipant

`POST /v1/participants/{participantId}/offboardings`. Stories OFFB-1 to OFFB-12.

**Purpose.** Starts an off-boarding attempt and answers when it has ended. The answer is the recorded attempt:

- `COMPLETED`: the participant is OFFBOARDED.
- `STOPPED`: a check failed or could not be performed. Nothing changed.
- `INTERRUPTED`: the checks passed, the participant is OFFBOARDING, but not every credential could be revoked or not every Tier 1 account disabled, the 60 second deadline was reached, or another error came after the Offboarding mark. Repeat the call.

What the service does, in order: reads the participant (404 if unknown; 409 invalidState if OFFBOARDED or the governance authority), takes the per-participant lock (409 resourceInUse if taken), runs the two checks (contracts on every agent of the participant, resource descriptions for a provider), writes a start entry, sets OFFBOARDING, suspends every VALID credential, revokes every VALID or SUSPENDED credential, disables the Tier 1 accounts that Onboarding recorded, sets OFFBOARDED and queues the e-mail. A repeat on a participant in OFFBOARDING skips the checks when an earlier attempt passed them or a forced request was confirmed.

Times: the checks end at most 30 seconds after the call started; the call ends at most 60 seconds after it started.

**Body.** `{"reason": "..."}`: required, 20 to 2000 characters, not only white space, no other member.

**Worked example (live).**

```
POST /v1/participants/5a0e0000-56fc-4322-9391-ea7731edd377/offboardings
Authorization: Bearer <token of operator1>
Content-Type: application/json

{"reason":"Documentation check of the off-boarding main flow."}
```

```
HTTP/1.1 201
Location: /v1/participants/5a0e0000-56fc-4322-9391-ea7731edd377/offboardings/8d492d5c-b684-4ff2-964d-a2ffd57550f8
Content-Type: application/json

{"id":"8d492d5c-b684-4ff2-964d-a2ffd57550f8",
 "participant":{"status":"OFFBOARDED","id":"5a0e0000-56fc-4322-9391-ea7731edd377"},
 "requestedBy":"25c1eb3b-024c-4975-a5bf-7468ea71cd95",
 "requestedAt":"2026-12-05T12:28:30.364Z",
 "reason":"Documentation check of the off-boarding main flow.",
 "finishedAt":"2026-12-05T12:28:30.405Z",
 "result":"COMPLETED",
 "checks":[{"check":"ACTIVE_CONTRACTS","outcome":"PASSED"},
           {"check":"ACTIVE_RESOURCE_DESCRIPTIONS","outcome":"PASSED"}],
 "revokedCredentials":1,"failedRevocations":0,
 "disabledAccounts":1,"disabledUserIds":["5a0e0000-56fc-4322-9391-ea7731edd377"],
 "failedAccounts":0,
 "notification":"QUEUED"}
```

A stopped attempt (contract example): `"result":"STOPPED"`, `"checks":[{"check":"ACTIVE_CONTRACTS","outcome":"FAILED","activeCount":3},{"check":"ACTIVE_RESOURCE_DESCRIPTIONS","outcome":"NOT_POSSIBLE"}]`, every count 0, `"notification":"NOT_APPLICABLE"`, participant status ACTIVE.

**Fields of the attempt.**

| Field | Meaning |
|---|---|
| `checks[].outcome` | PASSED (nothing active), FAILED (something active; `activeCount` given), NOT_POSSIBLE (could not be performed; counts as failed), NOT_APPLICABLE (for example resource descriptions of a consumer). Empty list on a repeat that skipped the checks |
| `revokedCredentials`, `failedRevocations` | Exact counts of this attempt |
| `disabledAccounts`, `disabledUserIds`, `failedAccounts` | Tier 1 accounts disabled through Users and Roles |
| `notification` | NOT_APPLICABLE, QUEUED, SENT or NO_ADDRESS, read from the outbox when the record is read |
| `recovered` | Present and true only when the recovery job closed the attempt |
| `forcedRequest` | Present only on a FORCED attempt |
| `interruptionReason` | ANOTHER_ATTEMPT_COMPLETED, present only on an INTERRUPTED attempt that outlived its lock while another attempt recorded COMPLETED or FORCED; the participant is then OFFBOARDED |

**Errors.** 400 invalidInput (path id not a UUID, reason missing, too short, too long, only white space, extra member), 401, 403, 404 resourceNotFound (unknown participant), 405, 406, 409 invalidState (already OFFBOARDED, or the governance authority), 409 resourceInUse (another attempt runs), 413, 415, 500, 503. See section 8.

Live examples:

```
POST .../5a0e0000-0000-4000-8000-000000000004/offboardings  (the governance authority)
409 {"type":"urn:problem-type:simpl:offboarding:invalidState","title":"Invalid state","status":409,
     "detail":"The governance authority cannot be offboarded.","instance":"urn:uuid:a354f303-..."}

POST .../offboardings with {"reason":"too short"}
400 {"type":"urn:problem-type:simpl:offboarding:invalidInput","title":"Invalid input","status":400,
     "detail":"reason must have 20 to 2000 characters.","instance":"urn:uuid:6dc0afa1-..."}
```

## 3. getOffboarding

`GET /v1/participants/{participantId}/offboardings/{offboardingId}`. Story OFFB-11.

**Purpose.** Reads one recorded attempt as it was recorded when it ended. Records never change; only `notification` follows the outbox (QUEUED becomes SENT). An attempt still running, or one that belongs to another participant, answers 404.

**Worked example (live).** The attempt of section 2, read 4 seconds later:

```
GET /v1/participants/5a0e0000-56fc-4322-9391-ea7731edd377/offboardings/8d492d5c-b684-4ff2-964d-a2ffd57550f8
Authorization: Bearer <token>
```

```
HTTP/1.1 200
{ ...same as the 201 answer..., "notification":"SENT"}
```

**Errors.** 400 (id not a UUID), 401, 403, 404 resourceNotFound ("No ended off-boarding attempt with this id."), 406, 500, 503.

## 4. createForcedOffboardingRequest

`POST /v1/participants/{participantId}/forcedOffboardingRequests`. Story OFFB-25.

**Purpose.** Records a request to off-board although a check could not be performed. Nothing is checked or changed yet; a second operator must confirm. Allowed only when the latest ended attempt of the participant is STOPPED with at least one NOT_POSSIBLE check and no FAILED check, the participant is ACTIVE and not the governance authority, and no other request is pending. The request expires after 3 working days, Monday to Friday, in Europe/Brussels.

**Body.** `{"reason": "..."}` with the same rules as in section 2.

**Worked example (contract).**

```
POST /v1/participants/5c0e7d8a-2b3f-4a91-b6c4-71d2e3f4a5b6/forcedOffboardingRequests
Content-Type: application/json

{"reason":"The participant closed its business in 2025 and its agent is gone. Its contracts ended; confirmed by letter of 2 December 2026."}
```

```
HTTP/1.1 201
Location: /v1/participants/5c0e7d8a-2b3f-4a91-b6c4-71d2e3f4a5b6/forcedOffboardingRequests/0193a700-1111-7a22-8b33-4c4d5e6f7a8b

{"id":"0193a700-1111-7a22-8b33-4c4d5e6f7a8b","participantId":"5c0e7d8a-2b3f-4a91-b6c4-71d2e3f4a5b6",
 "state":"PENDING","reason":"The participant closed its business ...",
 "basedOnOffboardingId":"0193a6fa-41b0-7d02-a1c3-5e6f7a8b9c0d",
 "requestedBy":"9b1c2d3e-4f50-4a6b-8c7d-0e1f2a3b4c5d",
 "requestedAt":"2026-12-04T11:45:00Z","expiresAt":"2026-12-09T11:45:00Z"}
```

**Errors.** 400, 401, 403, 404, 406, 409 invalidState (the latest attempt cannot be forced, or the participant is not ACTIVE or is the authority), 409 resourceInUse (a request is pending or an attempt runs), 413, 415, 500, 503.

Live example, on a participant whose latest attempt COMPLETED:

```
409 {"type":"urn:problem-type:simpl:offboarding:invalidState","title":"Invalid state","status":409,
     "detail":"The latest attempt did not stop only because a check could not be performed.", ...}
```

## 5. listForcedOffboardingRequests

`GET /v1/participants/{participantId}/forcedOffboardingRequests`. Story OFFB-25.

**Purpose.** Lists the requests of the participant, newest first. A request past its expiry is listed as EXPIRED.

**Query.** `states`: optional, one or more of PENDING, CONFIRMED, CANCELLED, EXPIRED; repeated (`?states=PENDING&states=EXPIRED`) or comma separated; no duplicates.

**Worked example (live).**

```
GET /v1/participants/5a0e0000-56fc-4322-9391-ea7731edd377/forcedOffboardingRequests?states=PENDING
200 {"items":[]}
```

With one pending request the item has the shape of section 4.

**Errors.** 400 invalidInput (an unknown or repeated `states` value; live: "states holds an unknown value."), 401, 403, 406, 500, 503. For an unknown participant the build answers 200 with an empty list, not 404 (DOC-CHECK.md, difference X7).

## 6. confirmForcedOffboardingRequest

`POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation`. Story OFFB-26. No body.

**Purpose.** A second operator confirms the request and the off-boarding runs. The checks run again. A FAILED check stops it (STOPPED, nothing changed). Otherwise the flow of section 2 runs and the result is FORCED, with `forcedRequest` naming requester, confirmer and reason. An error after the mark gives INTERRUPTED; an ordinary repeat (section 2) finishes it. Either way the request becomes CONFIRMED.

**Worked example (contract).**

```
POST /v1/participants/5c0e7d8a-2b3f-4a91-b6c4-71d2e3f4a5b6/forcedOffboardingRequests/0193a700-1111-7a22-8b33-4c4d5e6f7a8b/confirmation
Authorization: Bearer <token of a second operator>
```

```
HTTP/1.1 201
Location: /v1/participants/5c0e7d8a-.../offboardings/0193a702-2222-7b33-8c44-5d6e7f8a9b0c

{"id":"0193a702-2222-7b33-8c44-5d6e7f8a9b0c",
 "participant":{"id":"5c0e7d8a-2b3f-4a91-b6c4-71d2e3f4a5b6","status":"OFFBOARDED"},
 "requestedBy":"4e5f6a7b-8c9d-4e0f-9a1b-2c3d4e5f6a7b", ...,
 "result":"FORCED",
 "checks":[{"check":"ACTIVE_CONTRACTS","outcome":"NOT_POSSIBLE"},
           {"check":"ACTIVE_RESOURCE_DESCRIPTIONS","outcome":"NOT_APPLICABLE"}],
 "revokedCredentials":1,"failedRevocations":0,"disabledAccounts":1,
 "disabledUserIds":["3c4d5e6f-7a8b-4c9d-8e0f-1a2b3c4d5e6f"],"failedAccounts":0,
 "notification":"QUEUED",
 "forcedRequest":{"id":"0193a700-1111-7a22-8b33-4c4d5e6f7a8b",
   "requestedBy":"9b1c2d3e-4f50-4a6b-8c7d-0e1f2a3b4c5d",
   "confirmedBy":"4e5f6a7b-8c9d-4e0f-9a1b-2c3d4e5f6a7b",
   "reason":"The participant closed its business ..."}}
```

**Errors.** 400, 401, 403, 404 resourceNotFound (unknown request; live: "No forced off-boarding request with this id."), 406, 409 sameOperator (the requester confirms), 409 invalidState (the request is not PENDING), 409 resourceInUse, 500, 503.

## 7. cancelForcedOffboardingRequest

`POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation`. Story OFFB-25. No body.

**Purpose.** Any operator with IATTR_M, the requester included, cancels a PENDING request. Nothing else changes.

**Worked example (contract).**

```
POST /v1/participants/5c0e7d8a-.../forcedOffboardingRequests/0193a700-1111-7a22-8b33-4c4d5e6f7a8b/cancellation
200 {"id":"0193a700-1111-7a22-8b33-4c4d5e6f7a8b", ..., "state":"CANCELLED",
     "cancelledBy":"9b1c2d3e-4f50-4a6b-8c7d-0e1f2a3b4c5d"}
```

**Errors.** 400, 401, 403, 404 resourceNotFound, 406, 409 invalidState (not PENDING), 500, 503.

## 8. Error answers

Every error is `application/problem+json` with exactly `type`, `title`, `status`, `detail` and `instance` (`urn:uuid:` plus a correlation id that also appears in the log line `call refused`). Refused calls create no attempt and no request.

| Status | Problem type (`urn:problem-type:simpl:offboarding:` plus) | Title | When |
|---|---|---|---|
| 400 | `invalidInput` | Invalid input | Path id not a UUID, bad `states`, bad or missing reason, extra or duplicate member |
| 401 | `authenticationRequired` | Authentication required | No token, or a token that fails signature, issuer, audience or expiry |
| 403 | `accessDenied` | Access denied | No role IATTR_M |
| 404 | `resourceNotFound` | Resource not found | Unknown participant, attempt or request; attempt of another participant; attempt still running |
| 405 | `methodNotAllowed` (not in the contract) | Method not allowed | A method not declared for a known path. The answer has an `Allow` header |
| 406 | `notAcceptable` | Not acceptable | `Accept` allows neither `application/json` nor `application/problem+json` |
| 409 | `invalidState` | Invalid state | Participant OFFBOARDED or the governance authority; attempt not forceable; request not PENDING |
| 409 | `resourceInUse` | Resource in use | Another attempt runs, or a forced request is pending |
| 409 | `sameOperator` | Same operator | The requester confirms their own request |
| 413 | `payloadTooLarge` | Payload too large | Body over 16384 bytes |
| 415 | `unsupportedMediaType` | Unsupported media type | Body not `application/json` (create operations) |
| 500 | `internalError` | Internal error | Unexpected error before any change |
| 503 | `dependencyUnavailable` | Dependency unavailable | Store, or the Identity Provider before any change, not available |

An unavailable check target never gives 503: it gives a STOPPED attempt with NOT_POSSIBLE. After the Offboarding mark no 4xx or 5xx is given: errors end the attempt INTERRUPTED with 201.

## 9. The e-mail message

After COMPLETED or FORCED, the service publishes one message per attempt on the Kafka topic `notifications` (bootstrap `localhost:8485` from the host). Key: the attempt id. Value: plain JSON `{"channel":"email","to":"<applicantEmail>","subject":"...","message":"..."}`. The texts are in the user guide, section 6. Delivery is at least once. The contract's AsyncAPI file and decision AD-13 describe this message; it is not a CloudEvent.

## 10. Known limits of the API

| Limit | Criteria |
|---|---|
| A credential that someone else revoked meanwhile (the Identity Provider answers 200) is counted in `revokedCredentials` | OFFB-9/AC6, R-001 |
| 405 uses a problem type that is not in the contract's enum | R-011 |
| More than 20 agents: only the first 20 are asked and the contract check is NOT_POSSIBLE | R-008 |
| listForcedOffboardingRequests answers an empty list for an unknown participant | R-009 |
| Not verified black box in run 1: the 503 on a lost store (OFFB-3/AC7, OFFB-11/AC10), a token after expiry (OFFB-2/AC4 expiry case), and OFFB-2/AC5, OFFB-3/AC10, OFFB-4/AC8, AC9, OFFB-11/AC11, OFFB-12/AC8, AC11 | REPORT section 4 |
| No load test: response times and throughput are not measured | Q101, Q102 |
