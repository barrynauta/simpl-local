# Stub paths and shapes (written from the decided and published OpenAPI files)

All stubs are WireMock 'stubs' at http://stubs:8080 inside the stack, http://localhost:8480 from the host.
Stubs do not check tokens. Everything is JSON (application/json) unless noted. The base URLs are the
environment variables of the backend; the paths below are relative to those bases.

## Identity Provider Tier 1: OFFBOARDING_IDP_BASE_URL = http://stubs:8080/idp/tier1/v2

| Operation | Method and path | Notes |
|---|---|---|
| getParticipant | GET /participants/{participantId} | 200 ParticipantResponse: id, organization, tierOnePublicKey, applicantEmail, isAuthority, creationTimestamp, updateTimestamp, status (ACTIVE, OFFBOARDING, OFFBOARDED), statusChangeTimestamp, participantRoles ([PROVIDER] and/or [CONSUMER]), agents [{credentialId, credentialStatus, tier2Fqdn, registrationTimestamp}] |
| getParticipantStatus | GET /participants/{participantId}/status | 200 {id, status} only |
| updateParticipantStatus | PUT /participants/{participantId}/status | body {"status": "OFFBOARDING" or "OFFBOARDED"}; 200 ParticipantResponse. The stub then remembers the status |
| listParticipants | GET /participants?page&pageSize&sort&organization&publicGatewayUrl&creationTimestampFrom&creationTimestampTo&statuses | 200 {self,page,pageSize,total,items:[ParticipantResponse + credential{credentialId,status}]} |
| getParticipantCredentials (published) | GET /participants/{participantId}/credentials?status=VALID\|SUSPENDED\|REVOKED\|EXPIRED&page=0&pageSize=10 (max 100) | 200 {self,page,pageSize,total,renew:{requested:false},items:[CredentialDetailResponse]}; item required members: credentialId, status, issuanceDate, expiryDate, lastStatusChangeDate, participant{id,organization,creationTimestamp,updateTimestamp} |
| getCredential (published) | GET /credentials/{credentialId} | 200 CredentialDetailResponse (one item as above) |
| updateCredential (published) | PATCH /credentials/{credentialId} | body {"status": "SUSPENDED" or "REVOKED", "reason": string, required, max 1024}; 200 CredentialDetailResponse |

Status values of a credential: VALID, EXPIRED, REVOKED, SUSPENDED. Query parameter name for the credential
list filter is `status` (single value), paging `page` (from 0) and `pageSize` (default 10, 1 to 100).

### Statefulness of the stub (extension, decisions E113, E116, E124)
- After a PUT status answered 2xx the stub patches `status` in later getParticipant, getParticipantStatus and every item of listParticipants of that participant.
- A credential id belongs to the last participant whose answer listed it (credential list, getParticipant agents[], single read with participant.id). When another participant lists it, it is fresh for that participant (status as the test mapping says).
- A PATCH answered 2xx stores the new status for (owner, credentialId). Later credential lists, the single read and agents[].credentialStatus show it. A REVOKED credential is never changed back by a stub PATCH.
- Credential lists filtered by `status` drop items whose remembered status differs and, on the first page (no page or page=0), add remembered credentials of that participant that now have the requested status.
- To make a credential read as REVOKED at the start, answer it REVOKED in your mapping (before any PATCH). A PATCH the test mapping answers with 4xx or 5xx changes nothing.
- The journal (GET /__admin/requests, POST /__admin/requests/find) is untouched.

## Catalogue: OFFBOARDING_CATALOGUE_BASE_URL = http://stubs:8080/catalogue/v1
GET /participants/{participantId}/activeResourceDescriptionSummary
200 {"participantId": uuid, "active": integer >= 0, "countedAt": date-time} (all three required, no other member).
Default: active 0.

## Onboarding: OFFBOARDING_ONBOARDING_BASE_URL = http://stubs:8080/onboarding/v1
D105 gives the path as GET /v1/participants/{participantId}/tier1Users "relative to the Onboarding base". The base
already ends in /v1, so the stub answers BOTH
- GET http://stubs:8080/onboarding/v1/participants/{participantId}/tier1Users   (base + /participants/...)
- GET http://stubs:8080/onboarding/v1/v1/participants/{participantId}/tier1Users (base + /v1/participants/...)
200 {"participantId": uuid, "userIds": [string], "recordedBy": "ONBOARDING" or "BACKFILL"}. Default: one user id, equal to the participant id.

## Users and Roles: OFFBOARDING_USERSROLES_BASE_URL = http://stubs:8080/usersroles
- GET /users/{userId}: 200 User {id, username, firstName, lastName, email, roles[], enabled, federated}; the writeOnly `password` is not returned.
- PUT /users/{userId}: body UpdateUserRequest; the published contract answers 204 with no body (the default mapping does the same, not 200).
Default: user id = the participant id; enabled true.

## Participant agents (https, mTLS), not in the stubs
Host agent-NN.example (01 to 60) and agent-default.example, https port 443 on network `participants`.
GET https://{tier2Fqdn}/contract/v1/activeContractSummary -> 200 {"agreements": n, "negotiations": n, "countedAt": date-time} (only agent-default.example has a default mapping; every other host 404, D108).
WireMock admin of the agents: http://localhost:8481/__admin (host), http://agents:8080/__admin (stack); the Host header selects the mapping (use a `headers: {Host: {equalTo: "agent-07.example"}}` matcher).
Fixture: GET http://localhost:8481/test-fixtures/agent-credential-id/{host} -> text/plain credentialId of the host's certificate.
Also on the network: agent-untrusted.example (certificate not from the test CA) and agent-private.example (a private address).

## Default (smoke and load) participants
Participant ids starting with 5a0e0000- or 10ad0000- get: ACTIVE, participantRoles [CONSUMER], organization "Default Test Organization",
applicantEmail "participant@default.example", one agent {tier2Fqdn agent-default.example, credentialId = id of agent-default's certificate, credentialStatus VALID},
credential list with one VALID credential (id "c-" + participant id) and an empty list for the other statuses, PATCH credential 200, PUT status 200,
Catalogue 0, tier1Users [participant id], Users and Roles user enabled. Tests that set their own mapping for such an id should use priority 1 (default mappings are priority 5).

## Added on request of the backend writer
- GET /idp/tier1/v2/credentials/{credentialId} (getCredential): when the test sets no mapping for that URL, the stub answers it itself:
  200 CredentialDetailResponse for any credential id it has seen in a credential list, a single read, a PATCH or a getParticipant `agents[]`
  answer, with the remembered status (else the status last seen); 404 for an id it has never seen. A test mapping for the exact URL wins, and its
  status is still patched by the remembered state. (A priority 10 fallback mapping answers 404 with header X-Idp-Fallback; the extension upgrades it.)
- Calls the backend makes: PUT .../participants/{id}/status {"status":"OFFBOARDING"} expects 200; PATCH .../credentials/{id}
  {"status":"SUSPENDED" or "REVOKED","reason":"..."} expects 2xx; GET .../participants/{id}/credentials?status=VALID&page=0&pageSize=100, paging
  until a page has fewer than 100 items. The stub's `total` and `page` come from the test mapping; added remembered items appear on page 0 only.
