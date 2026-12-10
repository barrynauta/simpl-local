# Data model

## CDM mapping

The Offboarding service owns no master data. It refers to objects that other components own, by id only, and keeps its own audit and coordination data.

| Common data model concept | Owner | Held by Offboarding as |
|---|---|---|
| Participant (id, type, status, organisation, contact) | Identity Provider | `participant_id` (uuid) in every table; status read and changed through I3 and I4, never stored as master data |
| Credential (id, status) | Identity Provider | counts only (`revoked_credentials`, `failed_revocations`) |
| Agent (host, credential) | Identity Provider | not stored; read for each check |
| Tier 1 user | Users and Roles, ids recorded by Onboarding | `disabled_user_ids` (list of ids, at most 100) |
| Resource description | Catalogue | not stored; count only during the check |
| Contract, negotiation | Contract Manager of each agent | not stored; count only during the check |
| E-mail notification | Notification Service | `email_outbox` until relayed, then recipient and body are erased |
| Off-boarding attempt | Offboarding | `attempt_start` + `attempt_end` |
| Forced off-boarding request | Offboarding | `forced_request` |

## Logical model

```mermaid
classDiagram
    class OffboardingAttempt {
      id: uuid
      participantId: uuid
      requestedBy: string
      requestedAt: instant (micros)
      reason: string 20..2000
      checks: CheckOutcome[]
      result: COMPLETED | STOPPED | INTERRUPTED | FORCED
      finishedAt: instant
      participantStatus
      revokedCredentials, failedRevocations: int
      disabledAccounts, failedAccounts: int
      disabledUserIds: uuid[] (max 100)
      recovered: boolean
    }
    class ForcedOffboardingRequest {
      id: uuid
      participantId: uuid
      state: PENDING | CONFIRMED | CANCELLED | EXPIRED (derived)
      reason: string
      requestedBy, confirmedBy, cancelledBy
      requestedAt, expiresAt: instant
    }
    class EmailOutboxEntry {
      eventId: uuid
      state: HELD | QUEUED | SENT | NO_ADDRESS | VOID
      recipient, subject, body (erased after SENT)
      tries, lastTry, sentAt
    }
    class ParticipantLock {
      participantId: uuid
      ownerToken: uuid
      expiresAt: instant
    }
    ForcedOffboardingRequest "0..1" --> "1" OffboardingAttempt : basedOn
    ForcedOffboardingRequest "0..1" --> "0..1" OffboardingAttempt : resultingAttempt
    OffboardingAttempt "1" --> "0..1" EmailOutboxEntry
    ParticipantLock "0..1" ..> OffboardingAttempt : guards
```

The attempt is split in a start entry and an end entry so the application role only ever inserts (append only audit, m27). An attempt without an end entry is open; the recovery job closes it.

## Physical model (PostgreSQL 16, Liquibase `db/changelog/001-schema.sql`)

```mermaid
erDiagram
    attempt_start ||--o| attempt_end : "id = attempt_id"
    attempt_start ||--o| recovery_try : "id = attempt_id"
    attempt_start ||--o| email_outbox : "id = attempt_id"
    attempt_start {
      uuid id PK
      uuid participant_id
      varchar requested_by
      timestamptz requested_at
      varchar reason
      jsonb checks
      boolean checks_passed
      uuid forced_request_id
      varchar forced_requested_by
      varchar forced_confirmed_by
      varchar forced_reason
      varchar correlation_id
    }
    attempt_end {
      uuid attempt_id PK
      uuid participant_id
      varchar result
      timestamptz finished_at
      varchar participant_status
      int revoked_credentials
      int failed_revocations
      int disabled_accounts
      jsonb disabled_user_ids
      int failed_accounts
      boolean recovered
      varchar interruption_reason
    }
    recovery_try { uuid attempt_id PK
      timestamptz last_try }
    participant_lock { uuid participant_id PK
      uuid owner_token
      timestamptz expires_at }
    forced_request {
      uuid id PK
      uuid participant_id
      varchar state
      varchar reason
      uuid based_on_offboarding_id
      varchar requested_by
      timestamptz requested_at
      timestamptz expires_at
      varchar confirmed_by
      uuid offboarding_id
      varchar cancelled_by
    }
    email_outbox {
      uuid attempt_id PK
      uuid participant_id
      uuid event_id
      varchar state
      varchar recipient
      text subject
      text body
      int tries
      timestamptz last_try
      timestamptz sent_at
    }
    shedlock { varchar name PK
      timestamptz lock_until }
```

Constraints that carry rules:
- `attempt_end_one_completion`: unique `participant_id` where result is COMPLETED or FORCED (one completion per participant; a second one ends INTERRUPTED with ANOTHER_ATTEMPT_COMPLETED).
- `forced_request_one_pending`: at most one PENDING request per participant.
- `email_outbox_one_email`: at most one queued or sent e-mail per participant.
- `email_outbox_queued` orders the relay by `last_try nulls first` so every entry gets its turn (REG-005); `recovery_try.last_try` does the same for recovery.
- All timestamps are written with microsecond precision (REG-001, D159).

## Grants

| Role | Rights |
|---|---|
| `offboarding_owner` | owns the schema; Liquibase runs as this role |
| `offboarding` (application) | SELECT, INSERT on `attempt_start`, `attempt_end` (no UPDATE, no DELETE); SELECT, INSERT, UPDATE, DELETE on `recovery_try`, `participant_lock`, `forced_request`, `email_outbox`, `shedlock` |
| `offboarding_retention` | EXECUTE on `purge_attempts(cutoff)` only (SECURITY DEFINER, owned by the owner role); no table rights (D123) |
