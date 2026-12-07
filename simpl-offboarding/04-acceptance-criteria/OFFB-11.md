# OFFB-11: [API] Every off-boarding attempt is recorded and can be read back
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** every off-boarding attempt to be recorded and readable afterwards,  
**so that** the governance authority can always show who off-boarded whom, when, and why an attempt stopped.

Traces to: OB-R13, BP-OB.01, BP-OB.02, BP-OB.03, BP-OB.04, BP-OB.05, AD-10, AD-12, I1, I2, offboardParticipant, getOffboarding

### How

Have every attempt that ran recorded once, append only, with who (user id from the token), when (requested and finished), which participant, the result, the outcome of each check and how many credentials were revoked, plus a structured log line with a correlation id for every call including refused ones, and read a recorded attempt back via API (GET /v1/participants/{participantId}/offboardings/{offboardingId})

### Notes

- Refused calls (401, 403, 404, 409) go to the log only, as answered in A19; step 2 now says the same everywhere (S5).
- *Step 4, C10, C18, C25:* the record also holds how many Tier 1 accounts were disabled (disabledAccounts); refused calls answered 400 or 406 go to the log only as well; reading an attempt under the id of another participant answers 404.
- *Validation, decisions 1, 3 and 8:* the attempt also holds failedRevocations, disabledUserIds, failedAccounts and, for a forced attempt, forcedRequest (requester, confirmer, reason); the result can also be FORCED.
- *Validation round 2, M5, m24, m27, m28:* the attempt also holds the operator's mandatory reason (V1 proposed) and, when the recovery job closed it, recovered true. It is kept as a start entry and an end entry that are never changed (AD-24, V2 proposed); an attempt still running is not returned (404). The structured log line carries the full record, and the database role of the service cannot update or delete entries (m27). Attempt records follow the configured audit retention; once an e-mail is SENT, its recipient and body are deleted from the outbox entry (m24).
- *Factory run 1, A26, A38, A39, 5 Dec 2026:* the structured log line carries the record as a nested JSON object under the member offboarding, every member of the record its own field, never a serialised string (A26, AC15). When the store is lost after changes were made, the answer is 503, not 201, and the recovery job writes the record later as recovered (A38, AC18). A second attempt that reaches the end after the first outlived its lock ends INTERRUPTED with the reason "another attempt completed first" in its record (A39; how the answer shows it is A42).

## Acceptance criteria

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
**Given** a call to POST /v1/participants/{participantId}/offboardings is refused with 400, 401, 403, 404, 405, 406, 409, 413 or 415, or answered 500, or answered 503 before any change (the two 503 cases of A38 are written later by the recovery job: OFFB-3 AC15, OFFB-11 AC18)  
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
Traces to: OB-R13, AD-12, OWASP-10, CODE-30, m27, A26  
**Given** attempt A for participant P has ended  
**When** I compare the structured log line of A in central logging with the record of A  
**Then** the log line holds the record as a nested JSON object under the member offboarding, with every member of the record (operator, times, reason, result, checks and counts) as its own field, not as a serialised string (A26)  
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

**AC18 (corner)**  
Traces to: OB-R07, OB-R12, OB-R13, AD-24, offboardParticipant, A38, V2  
**Given** participant P passes its checks and the Offboarding service has set P to OFFBOARDED  
**And** the store of the Offboarding service is lost before the end entry of the attempt is written  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 503 Service Unavailable response with problem type urn:problem-type:simpl:offboarding:dependencyUnavailable, not 201  
**And** once the store is back and the lock has expired, the recovery job writes the end entry with result COMPLETED and recovered true and releases the e-mail, so exactly one EmailNotification is published for P
