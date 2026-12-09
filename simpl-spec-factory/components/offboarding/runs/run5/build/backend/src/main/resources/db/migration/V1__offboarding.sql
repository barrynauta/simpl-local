-- Offboarding service store (E104, D123, AD-12, AD-16, AD-24). Runs as the schema owner role.
CREATE TABLE attempt_start (
  id              uuid PRIMARY KEY,
  seq             bigint GENERATED ALWAYS AS IDENTITY UNIQUE,
  participant_id  uuid         NOT NULL,
  requested_by    varchar(255) NOT NULL,
  requested_at    timestamptz  NOT NULL,
  reason          varchar(2000) NOT NULL,
  checks          jsonb        NOT NULL,
  forced_request  jsonb,
  lock_owner      uuid,
  correlation_id  varchar(64),
  created_at      timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX attempt_start_participant ON attempt_start (participant_id, seq);

CREATE TABLE attempt_end (
  attempt_id           uuid PRIMARY KEY REFERENCES attempt_start (id),
  participant_id       uuid        NOT NULL,
  finished_at          timestamptz NOT NULL,
  result               varchar(16) NOT NULL CHECK (result IN ('COMPLETED','FORCED','STOPPED','INTERRUPTED','VOID')),
  participant_status   varchar(16),
  revoked_credentials  integer     NOT NULL DEFAULT 0,
  failed_revocations   integer     NOT NULL DEFAULT 0,
  disabled_user_ids    jsonb       NOT NULL DEFAULT '[]'::jsonb,
  failed_accounts      integer     NOT NULL DEFAULT 0,
  recovered            boolean     NOT NULL DEFAULT false,
  interruption_reason  varchar(40),
  created_at           timestamptz NOT NULL DEFAULT now()
);
-- At most one COMPLETED or FORCED end entry per participant (AD-16, M6).
CREATE UNIQUE INDEX attempt_end_one_completion ON attempt_end (participant_id) WHERE result IN ('COMPLETED','FORCED');

CREATE TABLE participant_lock (
  participant_id uuid PRIMARY KEY,
  owner          uuid        NOT NULL,
  expires_at     timestamptz NOT NULL
);

CREATE TABLE forced_request (
  id                      uuid PRIMARY KEY,
  seq                     bigint GENERATED ALWAYS AS IDENTITY UNIQUE,
  participant_id          uuid          NOT NULL,
  state                   varchar(12)   NOT NULL CHECK (state IN ('PENDING','CONFIRMED','CANCELLED','EXPIRED')),
  reason                  varchar(2000) NOT NULL,
  based_on_offboarding_id uuid          NOT NULL,
  requested_by            varchar(255)  NOT NULL,
  requested_at            timestamptz   NOT NULL,
  expires_at              timestamptz   NOT NULL,
  confirmed_by            varchar(255),
  offboarding_id          uuid,
  cancelled_by            varchar(255)
);
CREATE INDEX forced_request_participant ON forced_request (participant_id, seq);
-- At most one pending forced request per participant (Q103).
CREATE UNIQUE INDEX forced_request_one_pending ON forced_request (participant_id) WHERE state = 'PENDING';

CREATE TABLE outbox (
  id              uuid PRIMARY KEY,
  attempt_id      uuid         NOT NULL UNIQUE,
  participant_id  uuid         NOT NULL,
  state           varchar(12)  NOT NULL CHECK (state IN ('HELD','QUEUED','SENT','DROPPED')),
  recipient       varchar(255),
  organization    varchar(255),
  subject         text,
  body            text,
  event_id        uuid         NOT NULL,
  correlation_id  varchar(64),
  traceparent     varchar(64),
  created_at      timestamptz  NOT NULL DEFAULT now(),
  released_at     timestamptz,
  sent_at         timestamptz
);
-- One e-mail per participant (AD-16).
CREATE UNIQUE INDEX outbox_one_per_participant ON outbox (participant_id) WHERE state IN ('QUEUED','SENT');
CREATE INDEX outbox_queued ON outbox (state) WHERE state = 'QUEUED';

-- Audit retention (D123): the retention role may only execute this function.
CREATE FUNCTION purge_attempts(cutoff timestamptz) RETURNS integer
LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE
  n integer;
BEGIN
  DELETE FROM attempt_end WHERE finished_at < cutoff;
  GET DIAGNOSTICS n = ROW_COUNT;
  DELETE FROM attempt_start s WHERE s.requested_at < cutoff
    AND NOT EXISTS (SELECT 1 FROM attempt_end e WHERE e.attempt_id = s.id);
  RETURN n;
END;
$$;
REVOKE ALL ON FUNCTION purge_attempts(timestamptz) FROM PUBLIC;

-- Grants per role (E104, m27): the application may insert and read attempt entries, never update or delete them.
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'offboarding') THEN
    GRANT SELECT, INSERT ON attempt_start, attempt_end TO offboarding;
    GRANT SELECT, INSERT, UPDATE, DELETE ON participant_lock, forced_request, outbox TO offboarding;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'offboarding_retention') THEN
    GRANT EXECUTE ON FUNCTION purge_attempts(timestamptz) TO offboarding_retention;
  END IF;
END
$$;
