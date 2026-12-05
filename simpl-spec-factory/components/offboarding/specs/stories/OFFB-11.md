# OFFB-11: [API] Every off-boarding attempt is recorded and can be read back
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: simpl-offboarding/04-acceptance-criteria/OFFB-11.md at commit e9fc2ce7 (step 3 story with its step 4 criteria); criteria markup converted for the spec factory on 5 Dec 2026, words unchanged

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

have every attempt that ran recorded once, append only, with who (user id from the token), when (requested and finished), which participant, the result, the outcome of each check and how many credentials were revoked, plus a structured log line with a correlation id for every call including refused ones, and read a recorded attempt back via API (GET /v1/participants/{participantId}/offboardings/{offboardingId})

**So that**

the governance authority can always show who off-boarded whom, when, and why an attempt stopped.

Note: Refused calls (401, 403, 404, 409) go to the log only, as answered in A19; step 2 now says the same everywhere (S5).

Note (step 4, C10, C18, C25): the record also holds how many Tier 1 accounts were disabled (disabledAccounts); refused calls answered 400 or 406 go to the log only as well; reading an attempt under the id of another participant answers 404.

Note (validation, decisions 1, 3 and 8): the attempt also holds failedRevocations, disabledUserIds, failedAccounts and, for a forced attempt, forcedRequest (requester, confirmer, reason); the result can also be FORCED.

Note (validation round 2, M5, m24, m27, m28): the attempt also holds the operator's mandatory reason (V1 proposed) and, when the recovery job closed it, recovered true. It is kept as a start entry and an end entry that are never changed (AD-24, V2 proposed); an attempt still running is not returned (404). The structured log line carries the full record, and the database role of the service cannot update or delete entries (m27). Attempt records follow the configured audit retention; once an e-mail is SENT, its recipient and body are deleted from the outbox entry (m24).

Traces to: OB-R13, BP-OB.01, BP-OB.02, BP-OB.03, BP-OB.04, BP-OB.05, AD-10, AD-12, I1, I2, offboardParticipant, getOffboarding

Acceptance Criteria:

**AC1 (main)**
Traces to: OB-R13, AD-12, I2, getOffboarding, C10, decisions 1 and 8, m28, V1
**Given** I am an authenticated user with role IATTR_M
**And** attempt A for participant P has ended with result COMPLETED
**When** I invoke GET /v1/participants/{participantId}/offboardings/{offboardingId} for A
**Then** I receive a 200 OK response
**And** the body holds id, participant (id and status), requestedBy, requestedAt, finishedAt, reason, result, checks, revokedCredentials, failedRevocations, disabledAccounts, disabledUserIds, failedAccounts and notification, and no forcedRequest and no recovered
**And** reason is the reason given in the call that started A
**And** requestedBy equals the subject of the token of the operator who started A

**AC2 (main)**
Traces to: OB-R13, OB-R04, AD-12, getOffboarding
**Given** attempt A for participant P has ended with result STOPPED
**When** I read A through GET /v1/participants/{participantId}/offboardings/{offboardingId}
**Then** I see every check with its outcome, and activeCount for each FAILED check

**AC3 (main)**
Traces to: OB-R13, AD-12, getOffboarding, decision 8
**Given** attempt A for participant P has ended with result INTERRUPTED
**When** I read A through GET /v1/participants/{participantId}/offboardings/{offboardingId}
**Then** I receive a 200 OK response with result INTERRUPTED, participant.status OFFBOARDING, and revokedCredentials, failedRevocations, disabledAccounts, disabledUserIds and failedAccounts as answered when A ended

**AC4 (main)**
Traces to: OB-R13, A19, S5, AD-12, C25, AD-24, m31
**Given** a call to POST /v1/participants/{participantId}/offboardings is refused with 400, 401, 403, 404, 406, 409, 413 or 415, or answered 500 or 503
**When** I look for its record
**Then** no attempt record exists for that call
**And** one structured log line exists with a correlation id, the participantId, the answer status and, when the token was valid, the caller's user id

**AC5 (corner)**
Traces to: OB-R11, A19, getOffboarding
**Given** I am an authenticated user without role IATTR_M
**When** I invoke GET /v1/participants/{participantId}/offboardings/{offboardingId}
**Then** I receive a 403 Forbidden response with problem type urn:problem-type:simpl:offboarding:accessDenied

**AC6 (corner)**
Traces to: getOffboarding, C18
**Given** I am an authenticated user with role IATTR_M
**When** I invoke GET /v1/participants/{participantId}/offboardings/{offboardingId} with an offboardingId that does not exist, or with the id of an attempt that belongs to another participant than participantId
**Then** I receive a 404 Not Found response with problem type urn:problem-type:simpl:offboarding:resourceNotFound

**AC7 (corner)**
Traces to: getOffboarding
**Given** I am not authenticated
**When** I invoke GET /v1/participants/{participantId}/offboardings/{offboardingId}
**Then** I receive a 401 Unauthorized response with problem type urn:problem-type:simpl:offboarding:authenticationRequired

**AC8 (corner)**
Traces to: getOffboarding
**Given** I am an authenticated user with role IATTR_M
**When** I invoke GET /v1/participants/{participantId}/offboardings/{offboardingId} with an offboardingId or participantId that is not a UUID
**Then** I receive a 400 Bad Request response with problem type urn:problem-type:simpl:offboarding:invalidInput

**AC9 (corner)**
Traces to: getOffboarding
**Given** I am an authenticated user with role IATTR_M
**When** I invoke GET /v1/participants/{participantId}/offboardings/{offboardingId} with an Accept header that allows neither application/json nor application/problem+json
**Then** I receive a 406 Not Acceptable response with problem type urn:problem-type:simpl:offboarding:notAcceptable

**AC10 (corner)**
Traces to: getOffboarding
**Given** the store of the Offboarding service is unavailable
**When** I invoke GET /v1/participants/{participantId}/offboardings/{offboardingId}
**Then** I receive a 503 Service Unavailable response with problem type urn:problem-type:simpl:offboarding:dependencyUnavailable

**AC11 (corner)**
Traces to: getOffboarding
**Given** an unexpected error occurs while the Offboarding service reads an attempt
**When** I invoke GET /v1/participants/{participantId}/offboardings/{offboardingId}
**Then** I receive a 500 Internal Server Error response with problem type urn:problem-type:simpl:offboarding:internalError and no stack trace

**AC12 (corner)**
Traces to: AD-12, S4, getOffboarding
**Given** attempt A has been read once
**When** I read A again later, also after later attempts for the same participant
**Then** every member except notification has the same value as before

**AC13 (corner)**
Traces to: AD-12
**Given** any recorded attempt
**When** I compare its times
**Then** requestedAt is not later than finishedAt

**AC14 (corner)**
Traces to: AD-12, CODE-32, m24
**Given** any off-boarding call, accepted or refused
**When** I read its log line and its attempt record
**Then** neither holds the participant's e-mail address, a bearer token or any personal data other than the operator's user id and the reason the operator gave
**And** once the e-mail of an attempt is SENT, its outbox entry no longer holds the recipient or the body, only the attempt id and the state

**AC15 (corner)**
Traces to: OB-R13, AD-12, OWASP-10, CODE-30, m27
**Given** attempt A for participant P has ended
**When** I compare the structured log line of A in central logging with the record of A
**Then** the log line holds every member of the record (operator, times, reason, result, checks and counts)
**And** an UPDATE or DELETE on the attempt entries with the database role of the Offboarding service is refused by the database

**AC16 (corner)**
Traces to: OB-R13, AD-24, getOffboarding, M5, V2
**Given** attempt A for participant P has written its start entry and is still running
**When** I invoke GET /v1/participants/{participantId}/offboardings/{offboardingId} for A
**Then** I receive a 404 Not Found response with problem type urn:problem-type:simpl:offboarding:resourceNotFound
**And** once A has ended, the same call answers 200 with its result

**AC17 (corner)**
Traces to: AD-15, D4, getOffboarding, m31
**Given** any call to GET /v1/participants/{participantId}/offboardings/{offboardingId} that is refused with a 4xx or 5xx status
**When** I read the answer
**Then** its content type is application/problem+json and the body has exactly the members type, title, status, detail and instance, with a type starting urn:problem-type:simpl:offboarding:
