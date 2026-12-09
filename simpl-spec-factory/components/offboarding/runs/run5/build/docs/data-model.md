# Data model

Three parts (D141): the CDM classes the service uses and their mapping, the logical model, the physical model. The physical model is checked against `backend/src/main/resources/db/migration/V1__offboarding.sql` (Flyway, run as the schema owner role `offboarding_owner`).

The service owns one thing: the record of off-boarding attempts, forced requests, the participant lock and the e-mail outbox. The participant, its agents and its credentials belong to the Identity Provider. The service reads them and never stores them.

## Part 1: CDM

The CDM is a UML class diagram of the business classes, without technical ids and audit fields (D158). The names are those of the OpenAPI files (conceptual model of ARCHITECTURE.md section 7, D114).

```mermaid
classDiagram
  class Participant {
    organization
    applicantEmail
    isAuthority
    status
    statusChangeTimestamp
    participantRoles
  }
  class ParticipantAgent {
    tier2Fqdn
    credentialStatus
    registrationTimestamp
  }
  class Credential {
    status
    issuanceDate
    expiryDate
  }
  class Offboarding {
    requestedBy
    requestedAt
    finishedAt
    reason
    result
    revokedCredentials
    failedRevocations
    disabledAccounts
    disabledUserIds
    failedAccounts
    notification
    recovered
    interruptionReason
  }
  class ForcedOffboardingRequest {
    state
    reason
    requestedBy
    requestedAt
    expiresAt
    confirmedBy
    cancelledBy
  }
  class CheckOutcome {
    check
    outcome
    activeCount
  }
  Participant "1" -- "0..*" Credential : holds
  Participant "1" -- "0..*" ParticipantAgent : runs
  ParticipantAgent "0..*" -- "1" Credential : latest credential
  Participant "1" -- "0..*" Offboarding : is subject of
  Offboarding "1" -- "0..2" CheckOutcome : records
  Participant "1" -- "0..*" ForcedOffboardingRequest : is subject of
  ForcedOffboardingRequest "0..1" -- "0..1" Offboarding : confirmed as
```

### Mapping of fields to the CDM

| CDM class | Where it lives | Used how |
|---|---|---|
| Participant | Identity Provider (read through I3) | Read only: status, organization, applicantEmail, isAuthority, participantRoles, agents. The status is set through I4. Not stored here. |
| ParticipantAgent | Identity Provider | Read only: tier2Fqdn, credentialId and credentialStatus of the latest credential decide which agents are asked. |
| Credential | Identity Provider | Read per status (I5), suspended and revoked through I6. Only the counts are stored in the attempt. |
| Offboarding | tables `attempt_start` and `attempt_end` | requestedBy, requestedAt, reason from the start entry. finishedAt, result, revokedCredentials, failedRevocations, disabledUserIds, failedAccounts, recovered, interruptionReason from the end entry. disabledAccounts is the length of disabledUserIds. participant status after the attempt is `participant_status`. notification is derived from the outbox row. |
| CheckOutcome | column `attempt_start.checks` (jsonb, 0 to 2 items) | check, outcome, activeCount. |
| ForcedOffboardingRequest | table `forced_request` | state (PENDING, CONFIRMED, CANCELLED, EXPIRED; a PENDING row past `expires_at` shows EXPIRED at once, D146), reason, requestedBy, requestedAt, expiresAt, confirmedBy, cancelledBy, basedOnOffboardingId. |

The notification state is computed: NOT_APPLICABLE when the result is not COMPLETED or FORCED, NO_ADDRESS when no outbox row is released for it, QUEUED or SENT from `outbox.state`.

## Part 2: Logical model

Entities, keys and relations. Technical ids and audit fields are shown here.

```mermaid
classDiagram
  class AttemptStart {
    +id : UUID (key)
    +seq : sequence number (unique)
    participantId : UUID
    requestedBy : text
    requestedAt : instant
    reason : text
    checks : list of CheckOutcome
    forcedRequest : summary or none
    lockOwner : UUID
    correlationId : text
    createdAt : instant
  }
  class AttemptEnd {
    +attemptId : UUID (key, refers to AttemptStart)
    participantId : UUID
    finishedAt : instant
    result : COMPLETED, FORCED, STOPPED, INTERRUPTED, VOID
    participantStatus : text
    revokedCredentials : integer
    failedRevocations : integer
    disabledUserIds : list of text
    failedAccounts : integer
    recovered : boolean
    interruptionReason : text
    createdAt : instant
  }
  class ForcedRequest {
    +id : UUID (key)
    +seq : sequence number (unique)
    participantId : UUID
    state : PENDING, CONFIRMED, CANCELLED, EXPIRED
    reason : text
    basedOnOffboardingId : UUID
    requestedBy : text
    requestedAt : instant
    expiresAt : instant
    confirmedBy : text
    offboardingId : UUID
    cancelledBy : text
  }
  class ParticipantLock {
    +participantId : UUID (key)
    owner : UUID
    expiresAt : instant
  }
  class OutboxNotice {
    +id : UUID (key)
    attemptId : UUID (unique)
    participantId : UUID
    state : HELD, QUEUED, SENT, DROPPED
    recipient : text
    organization : text
    subject : text
    body : text
    eventId : UUID
    correlationId : text
    traceparent : text
    createdAt : instant
    releasedAt : instant
    sentAt : instant
  }
  AttemptStart "1" -- "0..1" AttemptEnd : closed by
  AttemptStart "1" -- "0..1" OutboxNotice : announces
  ForcedRequest "0..1" -- "0..1" AttemptStart : confirmed as
```

Rules held by the model:

- An attempt is append only: one start entry, at most one end entry, neither is ever updated (AD-12, AD-24). An attempt without an end entry is open until the recovery job closes it.
- At most one COMPLETED or FORCED end entry per participant (AD-16).
- At most one PENDING forced request per participant (Q103).
- At most one QUEUED or SENT e-mail per participant (AD-16).
- The lock row has an expiry, so a crashed attempt does not block for ever.
- The result VOID closes a start entry whose change never began. It is internal and is not shown by the API.
- `participantId` is not a foreign key: the participant is kept by another component.

## Part 3: Physical model

PostgreSQL 16, schema `public`, created by Flyway `V1__offboarding.sql`.

```mermaid
classDiagram
  class attempt_start {
    <<table>>
    id uuid PK
    seq bigint GENERATED ALWAYS AS IDENTITY, UNIQUE
    participant_id uuid NOT NULL
    requested_by varchar(255) NOT NULL
    requested_at timestamptz NOT NULL
    reason varchar(2000) NOT NULL
    checks jsonb NOT NULL
    forced_request jsonb
    lock_owner uuid
    correlation_id varchar(64)
    created_at timestamptz NOT NULL DEFAULT now()
  }
  class attempt_end {
    <<table>>
    attempt_id uuid PK, FK attempt_start.id
    participant_id uuid NOT NULL
    finished_at timestamptz NOT NULL
    result varchar(16) NOT NULL, CHECK in list
    participant_status varchar(16)
    revoked_credentials integer NOT NULL DEFAULT 0
    failed_revocations integer NOT NULL DEFAULT 0
    disabled_user_ids jsonb NOT NULL DEFAULT []
    failed_accounts integer NOT NULL DEFAULT 0
    recovered boolean NOT NULL DEFAULT false
    interruption_reason varchar(40)
    created_at timestamptz NOT NULL DEFAULT now()
  }
  class participant_lock {
    <<table>>
    participant_id uuid PK
    owner uuid NOT NULL
    expires_at timestamptz NOT NULL
  }
  class forced_request {
    <<table>>
    id uuid PK
    seq bigint GENERATED ALWAYS AS IDENTITY, UNIQUE
    participant_id uuid NOT NULL
    state varchar(12) NOT NULL, CHECK in list
    reason varchar(2000) NOT NULL
    based_on_offboarding_id uuid NOT NULL
    requested_by varchar(255) NOT NULL
    requested_at timestamptz NOT NULL
    expires_at timestamptz NOT NULL
    confirmed_by varchar(255)
    offboarding_id uuid
    cancelled_by varchar(255)
  }
  class outbox {
    <<table>>
    id uuid PK
    attempt_id uuid NOT NULL, UNIQUE
    participant_id uuid NOT NULL
    state varchar(12) NOT NULL, CHECK in list
    recipient varchar(255)
    organization varchar(255)
    subject text
    body text
    event_id uuid NOT NULL
    correlation_id varchar(64)
    traceparent varchar(64)
    created_at timestamptz NOT NULL DEFAULT now()
    released_at timestamptz
    sent_at timestamptz
  }
  attempt_start "1" -- "0..1" attempt_end : attempt_id
```

### Indexes

| Index | Table and columns | Purpose |
|---|---|---|
| attempt_start_participant | attempt_start (participant_id, seq) | Latest attempt of a participant. |
| attempt_end_one_completion | UNIQUE attempt_end (participant_id) WHERE result IN (COMPLETED, FORCED) | One completion per participant (AD-16, M6). |
| forced_request_participant | forced_request (participant_id, seq) | List by participant. |
| forced_request_one_pending | UNIQUE forced_request (participant_id) WHERE state = PENDING | One pending request (Q103). |
| outbox_one_per_participant | UNIQUE outbox (participant_id) WHERE state IN (QUEUED, SENT) | One e-mail per participant. |
| outbox_queued | outbox (state) WHERE state = QUEUED | Relay job picks up work. |

### Grants per role (E104, D123, E122)

| Role | Rights |
|---|---|
| offboarding_owner | Owns the database and schema. Runs the migration. Runs pg_dump and the restore (E122). |
| offboarding (application) | SELECT and INSERT on attempt_start and attempt_end. No UPDATE, no DELETE. SELECT, INSERT, UPDATE, DELETE on participant_lock, forced_request and outbox. Connection limit 40. |
| offboarding_retention | EXECUTE on function `purge_attempts(cutoff timestamptz)` only. No table rights. |

The function `purge_attempts` is SECURITY DEFINER with a fixed search_path. It deletes end entries finished before the cutoff and start entries older than the cutoff that have no end entry, and returns the count of end entries removed. Execute is revoked from PUBLIC.
