# Data model

This file follows decision D141 in three parts: the CDM classes the service uses, the logical
model, and the physical model. The names follow ARCHITECTURE.md section 7 and the schemas of
`offboarding-v1.yaml` (D114).

## 1. CDM classes the service uses

The service does not own the CDM (it is an architecture deliverable, A20). It maps the fields it
stores and returns onto the CDM classes of ARCHITECTURE.md section 7:

| CDM class | Where the service sees it | Mapping |
|---|---|---|
| `Participant` | Identity Provider `getParticipant` answer | `id`, `status`, `participantRoles`, `organization`, `applicantEmail`, `isAuthority` read; the service never stores the full record |
| `ParticipantAgent` | `agents[]` in the participant answer | `tier2Fqdn` is the address to call and the circuit-breaker key; `credentialId` and `credentialStatus` drive the checks |
| `Credential` | Identity Provider credential list | `credentialId` and `status` (VALID, SUSPENDED, REVOKED, EXPIRED) drive suspension and revocation |
| `Offboarding` | `attempt_start` + `attempt_end` tables | the attempt record returned by `offboardParticipant` and `getOffboarding` |

## 2. Logical model

Entities and relations, with the append-only and integrity rules of AD-24 and M5:

- **Attempt start** (`attempt_start`): one row per attempt that ran the checks. Append-only; the
  application role may insert but not update or delete. Holds `attempt_id`, `participant_id`,
  `requested_by`, `requested_at`, `reason`, the check outcomes (`checks` JSONB) and the forced
  request summary (`forced_request` JSONB) when the attempt was forced.
- **Attempt end** (`attempt_end`): one row per attempt that ended. Append-only. Holds the result
  (`COMPLETED`, `FORCED`, `STOPPED`, `INTERRUPTED`), the participant status at the end, exact
  counts (`revoked_credentials`, `failed_revocations`, `disabled_accounts`, `failed_accounts`), the
  disabled user ids, and the recovery and void flags. A unique partial index allows at most one
  non-void COMPLETED or FORCED end entry per participant (M6).
- **Participant lock** (`participant_lock`): one row per participant that holds a lock, with an
  owner token and `lock_until`. Reused across attempts.
- **Forced request** (`forced_request`): one row per forced request, with `state` (PENDING,
  CONFIRMED, CANCELLED, EXPIRED), requester, reason, `based_on_offboarding_id`, `requested_at`,
  `expires_at`, and the confirmer and resulting attempt id when confirmed.
- **Outbox** (`outbox`): one row per attempt that must send an e-mail, with `state` (QUEUED, SENT),
  `recipient`, `subject`, `body` and `event_id`. Once SENT the recipient and body are deleted,
  keeping the attempt id and state (m24).
- **ShedLock** (`shedlock`): lock rows for the scheduled jobs.

Relations: an attempt start has at most one end entry and at most one outbox entry. A forced
request references the stopped attempt it overrides and, when confirmed, the forced attempt it
started.

## 3. Physical model

PostgreSQL 16 (E104), database and user `offboarding`, schema migrated by Liquibase
(`db/changelog/db.changelog-master.xml`). Hibernate `ddl-auto: none`; the changelog is the only
source of DDL.

| Table | Key columns |
|---|---|
| `attempt_start` | `attempt_id UUID PK`, `participant_id UUID`, `requested_by VARCHAR(255)`, `requested_at TIMESTAMPTZ`, `reason VARCHAR(2000)`, `checks JSONB`, `forced_request JSONB` |
| `attempt_end` | `attempt_id UUID PK`, `participant_id UUID`, `result VARCHAR(16)`, `participant_status VARCHAR(16)`, `finished_at TIMESTAMPTZ`, `revoked_credentials INT`, `failed_revocations INT`, `disabled_accounts INT`, `disabled_user_ids JSONB`, `failed_accounts INT`, `recovered BOOL`, `interruption_reason VARCHAR(64)`, `voided BOOL` |
| `participant_lock` | `participant_id UUID PK`, `owner VARCHAR(64)`, `lock_until TIMESTAMPTZ` |
| `forced_request` | `id UUID PK`, `participant_id UUID`, `state VARCHAR(16)`, `reason VARCHAR(2000)`, `based_on_offboarding_id UUID`, `requested_by VARCHAR(255)`, `requested_at TIMESTAMPTZ`, `expires_at TIMESTAMPTZ`, `confirmed_by VARCHAR(255)`, `offboarding_id UUID`, `cancelled_by VARCHAR(255)` |
| `outbox` | `attempt_id UUID PK`, `participant_id UUID`, `state VARCHAR(16)`, `recipient VARCHAR(255)`, `subject TEXT`, `body TEXT`, `event_id UUID` |
| `shedlock` | `name VARCHAR(64) PK`, `lock_until TIMESTAMPTZ`, `locked_at TIMESTAMPTZ`, `locked_by VARCHAR(255)` |

Grants (E104, m27): the application role `offboarding` may insert attempt entries but not update or
delete them; the other tables it may read, insert, update and delete as the flow needs. The
`offboarding_retention` role may only execute `purge_attempts(cutoff)`, a `SECURITY DEFINER`
function that deletes outbox rows, end entries and unreferenced start entries older than the
cutoff (D123).

Timestamps: every instant the service stores, logs or returns is truncated to microseconds, the
precision of PostgreSQL `TIMESTAMPTZ` (D159).

## 4. Personal data

Only the operator's user id and the reason text are stored with an attempt (CODE-32). The outbox
recipient and body are deleted once the e-mail is SENT.
