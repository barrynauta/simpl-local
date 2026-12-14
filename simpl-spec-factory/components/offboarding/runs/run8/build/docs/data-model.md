# Data model (D141, D158)

## Conceptual model (CDM classes used)

Business classes only, no technical ids or audit fields (D158).

```mermaid
classDiagram
    class Participant {
        organization
        applicantEmail
        status : ParticipantStatus
        roles
    }
    class Agent {
        tier2Fqdn
        credentialStatus
    }
    class OffboardingAttempt {
        reason
        result : OffboardingResult
        revokedCredentials
        failedRevocations
        disabledAccounts
        failedAccounts
        notification : NotificationState
    }
    class CheckOutcome {
        check : CheckType
        outcome : Outcome
        activeCount
    }
    class ForcedOffboardingRequest {
        reason
        state : RequestState
        expiresAt
    }
    class OffboardingNotice {
        subject
        message
    }
    Participant "1" --> "0..*" Agent : runs
    Participant "1" --> "0..*" OffboardingAttempt : is subject of
    OffboardingAttempt "1" *-- "0..2" CheckOutcome
    Participant "1" --> "0..*" ForcedOffboardingRequest
    ForcedOffboardingRequest "0..1" --> "1" OffboardingAttempt : based on
    ForcedOffboardingRequest "0..1" --> "0..1" OffboardingAttempt : runs as
    OffboardingAttempt "1" --> "0..1" OffboardingNotice : sends
```

## Logical model

```mermaid
classDiagram
    class AttemptStart {
        <<entity>>
        id : uuid PK
        participantId : uuid
        requestedBy : text
        requestedAt : timestamp
        reason : text
        checks : json
        beforeChanges : boolean
        forcedRequestId : uuid
        lockToken : uuid
    }
    class AttemptEnd {
        <<entity>>
        attemptId : uuid PK FK
        result : text
        participantStatus : text
        finishedAt : timestamp
        counts and disabledUserIds
        recovered : boolean
        interruptionReason : text
    }
    class ParticipantLock {
        participantId : uuid PK
        ownerToken : uuid
        expiresAt : timestamp
    }
    class ForcedRequest {
        id : uuid PK
        participantId : uuid
        state : text
        basedOnOffboardingId : uuid
        requestedBy, confirmedBy, cancelledBy : text
        requestedAt, expiresAt : timestamp
        offboardingId : uuid
    }
    class EmailOutbox {
        eventId : uuid PK
        attemptId : uuid UNIQUE
        state : HELD QUEUED SENT DROPPED
        recipient, organization, subject, message
        correlationId, traceparent
        tries, lastTryAt, sentAt
    }
    AttemptStart "1" -- "0..1" AttemptEnd
    AttemptStart "1" -- "0..1" EmailOutbox
    ForcedRequest "0..1" -- "0..1" AttemptStart
```

## Physical model (PostgreSQL 16, Liquibase formatted SQL)

| Table | Keys and constraints | Grants |
|---|---|---|
| attempt_start | PK id; index (participant_id, requested_at) | offboarding: SELECT, INSERT only |
| attempt_end | PK attempt_id FK attempt_start; partial unique index: one COMPLETED or FORCED per participant | offboarding: SELECT, INSERT only |
| participant_lock | PK participant_id | offboarding: SELECT, INSERT, UPDATE, DELETE |
| forced_request | PK id; partial unique index: one PENDING per participant | same |
| email_outbox | PK event_id; unique attempt_id; unique QUEUED or SENT per participant | same |
| shedlock | PK name | same |
| purge_attempts(timestamptz) | SECURITY DEFINER function owned by offboarding_owner | offboarding_retention: EXECUTE only (D123) |

Roles (E122): offboarding_owner owns the schema and runs Liquibase; offboarding is the application; offboarding_retention
runs the purge. Timestamps are timestamptz with microsecond precision (D159). The file is
offboarding-be/src/main/resources/db/changelog/db.changelog-master.sql.
