# Data model

## Conceptual classes used (CDM, ARCHITECTURE.md section 7)

| Class | Where it lives in the build |
|---|---|
| Offboarding (attempt) | Owned: `attempt_start` and `attempt_end`. |
| CheckOutcome | Owned: JSON array `attempt_start.checks`. |
| ForcedOffboardingRequest | Owned: `forced_request`. |
| Participant, ParticipantAgent, Credential | Not stored. Read from the Identity Provider for each attempt. |
| EmailNotification | Owned until sent: `email_outbox`. |

## Logical model

- One attempt has one start entry and at most one end entry. Both are insert only (AD-12). An attempt without an end entry is open. The recovery job closes it (AD-24).
- An end entry is RECORDED (a result) or VOID (an unexpected error before the mark). Only one COMPLETED or FORCED end per participant (`completed_participant` unique).
- One participant has at most one PENDING forced request. A confirmed request points to the attempt it started (`offboarding_id`), and to the stopped attempt it is based on (`based_on`).
- One attempt has at most one outbox row. At most one mail per participant is QUEUED or SENT.

## Physical model (PostgreSQL 16, Flyway `V1__schema.sql`)

| Table | Key | Main columns |
|---|---|---|
| `attempt_start` | `id` uuid | participant_id, requested_by, requested_at, reason (max 2000), checks jsonb, forced_request jsonb, lock_owner, organization, started_at |
| `attempt_end` | `id` (references attempt_start) | participant_id, kind (RECORDED or VOID), finished_at, result, participant_status, revoked_credentials, failed_revocations, disabled_user_ids jsonb, failed_accounts, recovered, interruption_reason, completed_participant (unique) |
| `participant_lock` | participant_id | owner, expires_at |
| `forced_request` | `id` | participant_id, state, reason, based_on, requested_by, requested_at, expires_at, confirmed_by, offboarding_id, cancelled_by. Partial unique index: one PENDING per participant. |
| `email_outbox` | offboarding_id | participant_id, state, recipient, organization, subject, body, correlation_id, created_at, sent_at. Partial unique index: one QUEUED or SENT per participant. |
| `job_lock` | name | owner, expires_at |

## Roles and rights (D123)

| Role | Rights |
|---|---|
| `offboarding` (owner) | Runs Flyway. Owns the tables and the function `purge_attempts`. |
| `offboarding_app` | SELECT and INSERT on `attempt_start` and `attempt_end` (no UPDATE, no DELETE). Read and write on locks, forced requests and the outbox. |
| `offboarding_retention` | EXECUTE on `purge_attempts(cutoff)` only. The function is SECURITY DEFINER and deletes attempts and finished outbox rows older than the cutoff (retention P3650D by default). |
