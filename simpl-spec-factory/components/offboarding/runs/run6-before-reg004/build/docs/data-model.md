# Data model

Three parts, as D141 asks: the CDM, the logical model and the physical model. Following D158, the CDM is a UML class diagram of the business classes without technical ids or audit fields; the logical and physical models carry keys and audit fields. The physical model is checked against `offboarding-be/src/main/resources/db/changelog/001-schema.sql` (Liquibase, not Flyway, in this build).

## 1. CDM: business classes used

Source: ARCHITECTURE.md section 7. The service owns Offboarding, CheckOutcome and ForcedOffboardingRequest. It reads Participant, ParticipantAgent and Credential from the Identity Provider and never stores them.

```mermaid
classDiagram
    class Participant {
        organization
        applicantEmail
        isAuthority
        status: ACTIVE | OFFBOARDING | OFFBOARDED
        statusChangeTimestamp
        participantRoles: PROVIDER | CONSUMER
    }
    class ParticipantAgent {
        tier2Fqdn
        credentialStatus
        registrationTimestamp
    }
    class Credential {
        status: VALID | SUSPENDED | REVOKED | EXPIRED
        issuanceDate
        expiryDate
    }
    class Offboarding {
        requestedBy
        requestedAt
        finishedAt
        reason
        result: COMPLETED | STOPPED | INTERRUPTED | FORCED
        revokedCredentials
        failedRevocations
        disabledAccounts
        disabledUserIds
        failedAccounts
        notification: NOT_APPLICABLE | QUEUED | SENT | NO_ADDRESS
        recovered
        interruptionReason
    }
    class CheckOutcome {
        check: ACTIVE_CONTRACTS | ACTIVE_RESOURCE_DESCRIPTIONS
        outcome: PASSED | FAILED | NOT_POSSIBLE | NOT_APPLICABLE
        activeCount
    }
    class ForcedOffboardingRequest {
        state: PENDING | CONFIRMED | CANCELLED | EXPIRED
        reason
        requestedBy
        requestedAt
        expiresAt
        confirmedBy
        cancelledBy
    }
    Participant "1" -- "0..*" Credential : holds
    Participant "1" -- "0..*" ParticipantAgent : runs
    ParticipantAgent "0..*" -- "1" Credential : latest credential
    Participant "1" -- "0..*" Offboarding : is subject of
    Offboarding "1" -- "0..2" CheckOutcome : records
    Participant "1" -- "0..*" ForcedOffboardingRequest : is subject of
    ForcedOffboardingRequest "0..1" -- "0..1" Offboarding : confirmed as
    ForcedOffboardingRequest "0..*" -- "1" Offboarding : based on
```

### Mapping of fields to the CDM

| CDM field | API field (offboarding-v1.yaml) | Stored in |
|---|---|---|
| Offboarding (id) | `id`, `offboardingId` | `attempt_start.id`, `attempt_end.attempt_id` |
| Offboarding.requestedBy, requestedAt, reason | `requestedBy`, `requestedAt`, `reason` | `attempt_start` |
| Offboarding.finishedAt, result | `finishedAt`, `result` | `attempt_end` |
| Offboarding counts, disabledUserIds | `revokedCredentials`, `failedRevocations`, `disabledAccounts`, `disabledUserIds`, `failedAccounts` | `attempt_end` |
| Offboarding.notification | `notification` | derived in `OffboardingView`: NOT_APPLICABLE unless the result is COMPLETED or FORCED; NO_ADDRESS when there is no outbox row; else `outbox.state` (QUEUED or SENT) |
| Offboarding.recovered, interruptionReason | `recovered`, `interruptionReason` | `attempt_end` |
| CheckOutcome (0..2) | `checks[]` | `attempt_start.checks` (jsonb) |
| ForcedOffboardingRequest | `ForcedOffboardingRequest` | `forced_request` |
| Forced attempt: requester and confirmer | `forcedRequest` (ForcedRequestSummary) in `Offboarding` | `attempt_start.forced_request_id`, `forced_requested_by`, `forced_confirmed_by` |
| Participant, ParticipantAgent, Credential | `participantId` only | not stored; read from the Identity Provider per attempt |

## 2. Logical model

```mermaid
classDiagram
    class AttemptStart {
        <<entity>>
        id: UUID [PK]
        participantId: UUID
        requestedBy: String
        requestedAt: Instant
        reason: String
        checks: CheckOutcome[]
        checksPassed: boolean
        forcedRequestId: UUID [0..1]
        forcedRequestedBy: String [0..1]
        forcedConfirmedBy: String [0..1]
        lockExpiresAt: Instant
        createdAt: Instant
    }
    class AttemptEnd {
        <<entity>>
        attemptId: UUID [PK, FK]
        participantId: UUID
        void: boolean
        result: Result [0..1]
        participantStatus: Status [0..1]
        finishedAt: Instant
        revokedCredentials: int
        failedRevocations: int
        disabledAccounts: int
        disabledUserIds: UUID[]
        failedAccounts: int
        recovered: boolean
        interruptionReason: String [0..1]
        createdAt: Instant
    }
    class ForcedRequest {
        <<entity>>
        id: UUID [PK]
        participantId: UUID
        state: State
        reason: String
        basedOnOffboardingId: UUID
        requestedBy: String
        requestedAt: Instant
        expiresAt: Instant
        confirmedBy: String [0..1]
        offboardingId: UUID [0..1]
        cancelledBy: String [0..1]
        updatedAt: Instant
    }
    class ParticipantLock {
        <<entity>>
        participantId: UUID [PK]
        ownerToken: UUID
        expiresAt: Instant
    }
    class OutboxEntry {
        <<entity>>
        id: UUID [PK]
        attemptId: UUID [FK, unique]
        participantId: UUID
        state: QUEUED | SENT
        recipient, organization, subject, body
        correlationId, traceparent
        createdAt: Instant
        sentAt: Instant [0..1]
    }
    class JobLock {
        <<entity>>
        name: String [PK]
        lockUntil, lockedAt: Instant
        lockedBy: String
    }
    AttemptStart "1" -- "0..1" AttemptEnd : ended by
    AttemptStart "1" -- "0..1" OutboxEntry : notice
    ForcedRequest "0..1" -- "0..1" AttemptStart : forced attempt
    ForcedRequest "0..*" -- "1" AttemptStart : based on (stopped attempt)
```

Notes:

- One attempt is split into a start and an end entry, because the application role may only insert attempt entries (E104, m27). An attempt without an end entry is either running or cut off; the recovery job closes it after `lock_expires_at`.
- `void` marks an end entry that does not count (for example after another attempt completed; interruptionReason ANOTHER_ATTEMPT_COMPLETED).
- The links from ForcedRequest to attempts (`based_on_offboarding_id`, `offboarding_id`) are logical only; the schema has no foreign key on them.
- `participant_id` refers to the Identity Provider's participant; there is no foreign key across services.

## 3. Physical model

PostgreSQL 16, database `offboarding`. Liquibase applies `001-schema.sql` as the schema owner `offboarding_owner`.

### Tables

| Table | Column | Type | Null | Default / key |
|---|---|---|---|---|
| attempt_start | id | uuid | no | PK |
| | participant_id | uuid | no | |
| | requested_by | varchar(255) | no | |
| | requested_at | timestamptz | no | |
| | reason | varchar(2000) | no | |
| | checks | jsonb | no | |
| | checks_passed | boolean | no | |
| | forced_request_id | uuid | yes | |
| | forced_requested_by | varchar(255) | yes | |
| | forced_confirmed_by | varchar(255) | yes | |
| | lock_expires_at | timestamptz | no | |
| | created_at | timestamptz | no | clock_timestamp() |
| attempt_end | attempt_id | uuid | no | PK, FK attempt_start(id) |
| | participant_id | uuid | no | |
| | void | boolean | no | false |
| | result | varchar(16) | yes | |
| | participant_status | varchar(16) | yes | |
| | finished_at | timestamptz | no | |
| | revoked_credentials | integer | no | 0 |
| | failed_revocations | integer | no | 0 |
| | disabled_accounts | integer | no | 0 |
| | disabled_user_ids | jsonb | no | '[]' |
| | failed_accounts | integer | no | 0 |
| | recovered | boolean | no | false |
| | interruption_reason | varchar(64) | yes | |
| | created_at | timestamptz | no | clock_timestamp() |
| forced_request | id | uuid | no | PK |
| | participant_id | uuid | no | |
| | state | varchar(16) | no | |
| | reason | varchar(2000) | no | |
| | based_on_offboarding_id | uuid | no | |
| | requested_by | varchar(255) | no | |
| | requested_at | timestamptz | no | |
| | expires_at | timestamptz | no | |
| | confirmed_by | varchar(255) | yes | |
| | offboarding_id | uuid | yes | |
| | cancelled_by | varchar(255) | yes | |
| | updated_at | timestamptz | no | clock_timestamp() |
| participant_lock | participant_id | uuid | no | PK |
| | owner_token | uuid | no | |
| | expires_at | timestamptz | no | |
| outbox | id | uuid | no | PK |
| | attempt_id | uuid | no | UNIQUE, FK attempt_start(id) |
| | participant_id | uuid | no | |
| | state | varchar(16) | no | |
| | recipient | varchar(255) | yes | |
| | organization | varchar(255) | yes | |
| | subject | text | yes | |
| | body | text | yes | |
| | correlation_id | varchar(64) | yes | |
| | traceparent | varchar(64) | yes | |
| | created_at | timestamptz | no | clock_timestamp() |
| | sent_at | timestamptz | yes | |
| shedlock | name | varchar(64) | no | PK |
| | lock_until | timestamptz | no | |
| | locked_at | timestamptz | no | |
| | locked_by | varchar(255) | no | |

### Indexes

| Index | Definition | Purpose |
|---|---|---|
| attempt_start_participant | (participant_id, requested_at DESC) | Latest attempts of a participant |
| attempt_end_one_completion | UNIQUE (participant_id) WHERE result IN ('COMPLETED','FORCED') AND NOT void | At most one completed or forced off-boarding per participant (OFFB-4/AC9, A39) |
| forced_request_participant | (participant_id, requested_at DESC) | List requests of a participant |
| forced_request_one_pending | UNIQUE (participant_id) WHERE state = 'PENDING' | At most one pending forced request per participant (Q103) |
| outbox_queued | (state) WHERE state = 'QUEUED' | Fast pick-up by the relay |

### Roles and grants (E104, D123)

| Role | Used by | Grants |
|---|---|---|
| offboarding_owner | Liquibase at start (`OFFBOARDING_DB_OWNER_USER`) | Owns all tables and the function |
| offboarding | The application (`OFFBOARDING_DB_USER`) | SELECT, INSERT on attempt_start and attempt_end (no UPDATE, no DELETE); SELECT, INSERT, UPDATE, DELETE on forced_request, participant_lock, outbox, shedlock |
| offboarding_retention | The retention job (`OFFBOARDING_DB_RETENTION_USER`) | EXECUTE on purge_attempts(timestamptz) only; no direct table grants |
| PUBLIC | | All rights on attempt_start, attempt_end and purge_attempts revoked |

The roles themselves are created outside the changelog (in the test stack by `stack/postgres`). The grant to `offboarding_retention` is given only when that role exists.

### Function purge_attempts

```
purge_attempts(cutoff timestamptz) RETURNS integer
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public
```

It runs with the owner's rights. In order it deletes:

1. outbox rows of attempts with `requested_at < cutoff`;
2. attempt_end rows of those attempts;
3. attempt_start rows with `requested_at < cutoff` that have no outbox row left.

It returns the number of attempt_start rows deleted. The retention job calls it with `now - OFFBOARDING_AUDIT_RETENTION` (default P3650D, about 10 years).
