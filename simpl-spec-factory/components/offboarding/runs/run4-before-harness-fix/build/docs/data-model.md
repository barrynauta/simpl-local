# Data model: Offboarding (D124, D141, API-01, DDD-03)

Three levels: the CDM (conceptual), the logical model of the component, and the physical PostgreSQL schema (`backend/src/main/resources/db/migration/V1__schema.sql`). Names follow the OpenAPI file `docs/openapi.yaml` (D101, m5).

## 1. CDM (conceptual)

From ARCHITECTURE.md section 7. The component owns Offboarding, CheckOutcome and ForcedOffboardingRequest. Participant, ParticipantAgent and Credential belong to the Identity Provider; the component reads and changes them only through its API (MACH-02, MSV-02).

```mermaid
classDiagram
    class Participant { id; organization; applicantEmail; isAuthority; status; statusChangeTimestamp; participantRoles }
    class ParticipantAgent { tier2Fqdn; credentialId; credentialStatus; registrationTimestamp }
    class Credential { credentialId; status; issuanceDate; expiryDate }
    class Offboarding { id; requestedBy; requestedAt; finishedAt; reason; result; revokedCredentials; failedRevocations; disabledAccounts; disabledUserIds; failedAccounts; notification; recovered; interruptionReason }
    class ForcedOffboardingRequest { id; state; reason; basedOnOffboardingId; requestedBy; requestedAt; expiresAt; confirmedBy; cancelledBy }
    class CheckOutcome { check; outcome; activeCount }
    Participant "1" -- "0..*" Credential : holds
    Participant "1" -- "0..*" ParticipantAgent : runs
    Participant "1" -- "0..*" Offboarding : is subject of
    Offboarding "1" -- "0..2" CheckOutcome : records
    Participant "1" -- "0..*" ForcedOffboardingRequest : is subject of
    ForcedOffboardingRequest "0..1" -- "0..1" Offboarding : confirmed as
```

## 2. CDM to API and store mapping

| CDM class.member | API (offboarding-v1.yaml) | Logical (Java) | Physical (table.column) |
|---|---|---|---|
| Offboarding.id | Offboarding.id, path offboardingId | AttemptRecord.id | attempt_start.id, attempt_end.offboarding_id |
| Offboarding (participant) | Offboarding.participant.id, .status | AttemptRecord.participantId, participantStatus | attempt_start.participant_id, attempt_end.participant_status |
| Offboarding.requestedBy | requestedBy | AttemptRecord.requestedBy | attempt_start.requested_by |
| Offboarding.requestedAt | requestedAt | AttemptRecord.requestedAt | attempt_start.requested_at |
| Offboarding.finishedAt | finishedAt | AttemptRecord.finishedAt | attempt_end.finished_at |
| Offboarding.reason | reason | AttemptRecord.reason | attempt_start.reason |
| Offboarding.result | result | Types.Result | attempt_end.result |
| Offboarding.revokedCredentials, failedRevocations | same | AttemptStore.End | attempt_end.revoked_credentials, failed_revocations |
| Offboarding.disabledAccounts, disabledUserIds, failedAccounts | same | AttemptStore.End | attempt_end.disabled_accounts, disabled_user_ids (jsonb), failed_accounts |
| Offboarding.notification | notification | Types.NotificationState (from outbox state) | outbox.state (HELD, QUEUED, SENT, NO_ADDRESS, DROPPED) |
| Offboarding.recovered | recovered | AttemptStore.End.recovered | attempt_end.recovered |
| Offboarding.interruptionReason | interruptionReason | AttemptStore.End.interruptionReason | attempt_end.interruption_reason |
| CheckOutcome | checks[] | domain.CheckOutcome | attempt_start.checks (jsonb), attempt_start.checks_passed |
| Offboarding.forcedRequest | forcedRequest | AttemptRecord.ForcedSummary | attempt_start.forced_request_id, forced_requested_by, forced_confirmed_by, forced_reason |
| ForcedOffboardingRequest.* | ForcedOffboardingRequest | ForcedRequestStore.Request | forced_request.* (id, participant_id, state, reason, based_on_offboarding_id, requested_by, requested_at, expires_at, confirmed_by, cancelled_by, offboarding_id) |
| ForcedOffboardingRequest.state EXPIRED | state | Request.effectiveState (read time) and the expiry job | forced_request.state |
| Participant, ParticipantAgent, Credential | not stored | domain.Participant, Participant.Agent | none (read from the Identity Provider per call) |

Value sets are identical in the CDM, the API enums and the Java enums (`domain/Types.java`, DDD-04).

## 3. Logical model

- An attempt is append only (AD-12): a start entry when the checks end, an end entry when it finishes. An attempt with a start but no end is open; the recovery job closes it (AD-24).
- A void end entry (`void = true`) marks an attempt that never reached a change because the participant stayed ACTIVE; void attempts are not listed.
- At most one COMPLETED or FORCED end per participant (A39, A42): the second gets INTERRUPTED with interruptionReason ANOTHER_ATTEMPT_COMPLETED.
- The lock row holds one attempt per participant at a time (AD-16); it expires after OFFBOARDING_LOCK_TTL.
- The outbox row is written HELD with the start entry and released when the attempt ends OFFBOARDED (AD-13); at most one QUEUED or SENT row per participant. SENT clears recipient and body.
- A forced request is PENDING until confirmed, cancelled or expired; at most one PENDING per participant.

## 4. Physical model

| Table | Key | Constraints and indexes | Grants (E104, D123) |
|---|---|---|---|
| attempt_start | id uuid | index (participant_id, requested_at desc) | offboarding: SELECT, INSERT only |
| attempt_end | offboarding_id uuid, FK attempt_start | partial unique (participant_id) where result in (COMPLETED, FORCED) | offboarding: SELECT, INSERT only |
| offboarding_lock | participant_id | none | offboarding: SELECT, INSERT, UPDATE, DELETE |
| outbox | offboarding_id, FK attempt_start | partial unique (participant_id) where state in (QUEUED, SENT); index on created_at where QUEUED | offboarding: full DML |
| forced_request | id | partial unique (participant_id) where state = PENDING | offboarding: full DML |
| function purge_attempts(cutoff) | | SECURITY DEFINER, deletes attempts and their rows older than the cutoff | offboarding_retention: EXECUTE only |

Roles: `offboarding_owner` owns the schema and runs Flyway; `offboarding` is the application role; `offboarding_retention` runs the retention job (D123). Retention is OFFBOARDING_AUDIT_RETENTION (P10Y).
