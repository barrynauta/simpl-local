-- Migrates the upstream onboarding-be 3.0.4 data (database auth_onboarding, Liquibase schema) into the build's schema
-- (run 6, Flyway V1, database auth_onboarding_mig). Runs inside auth_onboarding_mig as postgres; reads the source over dblink.
-- The source is only read. migrate.py fills the temp table applicant_map (upstream username -> Keycloak user id) before this file.
-- Ids are kept: every request, document, comment, template, document template and rule keeps its upstream id, so stored links stay valid.
\set ON_ERROR_STOP on
CREATE EXTENSION IF NOT EXISTS dblink;
BEGIN;
SELECT dblink_connect('src', 'dbname=auth_onboarding user=postgres');

-- ---------------------------------------------------------------- source tables (typed copies)
CREATE TEMP TABLE s_pt AS SELECT * FROM dblink('src', 'select id, value, label from participant_type') AS t(id uuid, value text, label text);
CREATE TEMP TABLE s_st AS SELECT * FROM dblink('src', 'select id, value, label from onboarding_status') AS t(id uuid, value text, label text);
CREATE TEMP TABLE s_mime AS SELECT * FROM dblink('src', 'select id, value, description from mime_type') AS t(id uuid, value text, description text);
CREATE TEMP TABLE s_tpl AS SELECT * FROM dblink('src', 'select id, participant_type_id, creation_timestamp, update_timestamp, expiration_timeframe, description, expiration_timeframe_timeunit, application_instructions from onboarding_procedure_template')
  AS t(id uuid, participant_type_id uuid, created timestamptz, updated timestamptz, tf bigint, description text, unit text, instructions text);
CREATE TEMP TABLE s_dt AS SELECT * FROM dblink('src', 'select id, description, mandatory, mime_type_id, creation_timestamp, update_timestamp, name, type from document_template')
  AS t(id uuid, description text, mandatory boolean, mime_type_id uuid, created timestamptz, updated timestamptz, name text, type text);
CREATE TEMP TABLE s_tpl_dt AS SELECT * FROM dblink('src', 'select onboarding_procedure_template_id, document_template_id from onboarding_procedure_template_document_template') AS t(tpl uuid, dt uuid);
CREATE TEMP TABLE s_tpl_ia AS SELECT * FROM dblink('src', 'select onboarding_procedure_template_id, identity_attribute_code from onboarding_procedure_template_identity_attribute') AS t(tpl uuid, code text);
CREATE TEMP TABLE s_rule AS SELECT * FROM dblink('src', 'select id, name, description, valid_since, valid_to, active, type, auto_approval, required, content_validation_uri, creation_timestamp, update_timestamp, document_template_id, onboarding_procedure_template_id, strategy, parent_id, eidas_person_type, eidas_attribute, eidas_attribute_condition, eidas_attribute_value from validation_rule')
  AS t(id uuid, name text, description text, valid_since timestamptz, valid_to timestamptz, active boolean, type text, auto_approval boolean, required boolean, uri text, created timestamptz, updated timestamptz, dt uuid, tpl uuid, strategy text, parent_id uuid, e_person text, e_attr text, e_cond text, e_value text);
CREATE TEMP TABLE s_app AS SELECT * FROM dblink('src', 'select id, username, firstname, lastname, email from onboarding_applicant') AS t(id uuid, username text, firstname text, lastname text, email text);
CREATE TEMP TABLE s_req AS SELECT * FROM dblink('src', 'select id, onboarding_procedure_template_id, onboarding_status_id, creation_timestamp, update_timestamp, expiration_timeframe, participant_id, rejection_cause, onboarding_applicant_id, organization, participant_type_id, last_status_update_timestamp, expiration_timeframe_timeunit, credential_id from onboarding_request')
  AS t(id uuid, tpl uuid, status_id uuid, created timestamptz, updated timestamptz, tf bigint, participant_id uuid, rejection_cause text, applicant_id uuid, organization text, pt uuid, last_status timestamptz, unit text, credential_id text);
CREATE TEMP TABLE s_req_ia AS SELECT * FROM dblink('src', 'select onboarding_request_id, identity_attribute_code from onboarding_request_identity_attribute') AS t(req uuid, code text);
CREATE TEMP TABLE s_doc AS SELECT * FROM dblink('src', 'select id, document_template_id, onboarding_request_id, description, content, creation_timestamp, update_timestamp, filename, filesize, mime_type_id from document')
  AS t(id uuid, dt uuid, req uuid, description text, content bytea, created timestamptz, updated timestamptz, filename text, filesize bigint, mime_type_id uuid);
CREATE TEMP TABLE s_comment AS SELECT * FROM dblink('src', 'select id, onboarding_request_id, author, content, creation_timestamp, update_timestamp from comment')
  AS t(id uuid, req uuid, author text, content text, created timestamptz, updated timestamptz);
CREATE TEMP TABLE s_exec AS SELECT * FROM dblink('src', 'select id, document_id, onboarding_request_id, execution_start_date, execution_end_date, status, rule_name, rule_description, rule_type, rule_auto_approval, rule_required, rule_content_validation_uri, rule_strategy, parent_execution_id, rule_eidas_person_type, rule_eidas_attribute, rule_eidas_attribute_condition, rule_eidas_attribute_value, creation_timestamp from validation_rule_execution')
  AS t(id uuid, doc uuid, req uuid, started timestamptz, ended timestamptz, status text, name text, description text, type text, auto_approval boolean, required boolean, uri text, strategy text, parent uuid, e_person text, e_attr text, e_cond text, e_value text, created timestamptz);
CREATE TEMP TABLE s_remark AS SELECT * FROM dblink('src', 'select execution_id, remark::text from validation_rule_execution_remark') AS t(exec uuid, remark text);
SELECT dblink_disconnect('src');

-- ---------------------------------------------------------------- reference data: upstream ids and labels win (matched by value)
-- The build seeds its own rows with fixed ids. Nothing references them yet in a fresh database, so they are replaced.
DELETE FROM participant_type WHERE value NOT IN (SELECT value FROM s_pt);
UPDATE participant_type p SET id = s.id, label = coalesce(s.label, p.label) FROM s_pt s WHERE p.value = s.value;
INSERT INTO participant_type (id, value, label) SELECT id, value, coalesce(label, value) FROM s_pt WHERE value NOT IN (SELECT value FROM participant_type);
DELETE FROM onboarding_status WHERE value NOT IN (SELECT value FROM s_st);
UPDATE onboarding_status o SET id = s.id, label = coalesce(s.label, o.label) FROM s_st s WHERE o.value = s.value;
DELETE FROM mime_type WHERE value NOT IN (SELECT value FROM s_mime);   -- the build's image/png and image/jpeg seed rows: upstream has only what was created there
UPDATE mime_type m SET id = s.id, description = s.description FROM s_mime s WHERE m.value = s.value;
INSERT INTO mime_type (id, value, description) SELECT id, value, description FROM s_mime WHERE value NOT IN (SELECT value FROM mime_type);

-- ---------------------------------------------------------------- templates
INSERT INTO onboarding_template (id, participant_type_id, description, expiration_timeframe, expiration_unit, application_instructions, created_at, updated_at)
SELECT id, participant_type_id, description, tf, unit, instructions, created, coalesce(updated, created) FROM s_tpl;
-- upstream links document templates to templates through a join table; the build gives each document template one owner
INSERT INTO document_template (id, template_id, position, name, description, mandatory, mime_type_id, type, created_at, updated_at)
SELECT d.id, j.tpl, row_number() OVER (PARTITION BY j.tpl ORDER BY d.created, d.id) - 1, d.name, d.description, d.mandatory, d.mime_type_id, d.type, d.created, coalesce(d.updated, d.created)
FROM s_dt d JOIN s_tpl_dt j ON j.dt = d.id;
INSERT INTO template_identity_attribute (template_id, position, code)
SELECT tpl, row_number() OVER (PARTITION BY tpl ORDER BY code) - 1, code FROM s_tpl_ia;
-- rules: parents first (the build's FK on parent_id)
INSERT INTO validation_rule (id, template_id, parent_id, position, rule_type, name, description, valid_since, valid_to, active, for_approval, required,
                             document_template_id, validation_uri, strategy, eidas_person_type, eidas_attribute_id, eidas_condition, eidas_value, created_at, updated_at)
SELECT r.id, coalesce(r.tpl, p.tpl), r.parent_id, row_number() OVER (PARTITION BY coalesce(r.tpl, p.tpl), r.parent_id ORDER BY r.created, r.id) - 1,
       r.type, r.name, coalesce(r.description, ''), r.valid_since, r.valid_to, r.active, r.auto_approval, r.required, r.dt, r.uri, r.strategy, r.e_person,
       CASE WHEN r.e_attr ~* '^[0-9a-f-]{36}$' THEN r.e_attr::uuid END,   -- upstream keeps the eIDAS attribute as text, the build as an id
       r.e_cond, r.e_value, r.created, coalesce(r.updated, r.created)
FROM s_rule r LEFT JOIN s_rule p ON p.id = r.parent_id
ORDER BY (r.parent_id IS NOT NULL), r.created;

-- ---------------------------------------------------------------- requests
INSERT INTO onboarding_request (id, version, status, participant_type_id, template_id, organization, contact_email, applicant_sub, applicant_username,
       applicant_first_name, applicant_last_name, applicant_email, applicant_realm, auth_provider, rejection_cause, expiration_timeframe, expiration_unit,
       participant_id, credential_id, created_at, updated_at, last_status_update_at)
SELECT r.id, 0, st.value, r.pt, r.tpl, r.organization,
       a.email,                                    -- contactEmail does not exist in 3.0.4: the applicant's e-mail
       coalesce(m.kc_id, 'upstream-applicant:' || a.id),   -- the build owns requests by token subject; upstream by its own applicant row
       a.username, a.firstname, a.lastname, a.email, 'onboarding',
       'SIMPL_AUTH',                               -- upstream 3.0.4 does not record the login provider
       r.rejection_cause, r.tf, r.unit, r.participant_id, r.credential_id, r.created, coalesce(r.updated, r.created), r.last_status
FROM s_req r JOIN s_st st ON st.id = r.status_id JOIN s_app a ON a.id = r.applicant_id LEFT JOIN applicant_map m ON m.username = a.username;
INSERT INTO request_identity_attribute (request_id, position, code)
SELECT req, row_number() OVER (PARTITION BY req ORDER BY code) - 1, code FROM s_req_ia;
INSERT INTO request_document (id, request_id, position, document_template_id, template_name, template_description, description, mandatory, mime_type_id,
       mime_value, mime_description, type, filename, content, filesize, content_version, requested_by_notary, created_at, updated_at)
SELECT d.id, d.req, row_number() OVER (PARTITION BY d.req ORDER BY d.created, d.id) - 1, d.dt, t.name, t.description, d.description,
       coalesce(t.mandatory, true),                -- a document the notary asked for has no template upstream and is mandatory (API shows mandatory true)
       coalesce(d.mime_type_id, t.mime_type_id), mm.value, mm.description, coalesce(t.type, 'UPLOAD'), d.filename, d.content,
       CASE WHEN d.content IS NULL THEN NULL ELSE coalesce(d.filesize, octet_length(d.content)) END,
       CASE WHEN d.content IS NULL THEN 0 ELSE 1 END, d.dt IS NULL, d.created, coalesce(d.updated, d.created)
FROM s_doc d LEFT JOIN s_dt t ON t.id = d.dt LEFT JOIN s_mime mm ON mm.id = coalesce(d.mime_type_id, t.mime_type_id);
INSERT INTO request_comment (id, request_id, author, content, created_at, updated_at)
SELECT id, req, author, content, created, coalesce(updated, created) FROM s_comment;
-- rule executions become the request's rule snapshot with its outcome; upstream does not keep the source rule id
INSERT INTO request_rule (id, request_id, parent_id, position, source_rule_id, rule_type, name, description, for_approval, required, document_id, validation_uri,
       strategy, eidas_person_type, eidas_attribute_id, eidas_condition, eidas_value, status, remarks, execution_start, execution_end, evaluated_signature)
SELECT e.id, CASE WHEN e.parent IS NULL THEN e.req END, e.parent, row_number() OVER (PARTITION BY e.req, e.parent ORDER BY e.created, e.id) - 1, NULL,
       e.type, e.name, coalesce(e.description, ''), e.auto_approval, e.required, e.doc, e.uri, e.strategy, e.e_person,
       CASE WHEN e.e_attr ~* '^[0-9a-f-]{36}$' THEN e.e_attr::uuid END, e.e_cond, e.e_value, e.status,
       (SELECT json_agg(x.remark::json)::text FROM s_remark x WHERE x.exec = e.id), e.started, e.ended, NULL
FROM s_exec e ORDER BY (e.parent IS NOT NULL), e.created;

-- not carried over (no place in the build's schema): event_log (status history), shedlock, databasechangelog*; migrate.py counts them
COMMIT;

-- counts, source next to target
SELECT 'participant types' AS what, (SELECT count(*) FROM s_pt) AS source, (SELECT count(*) FROM participant_type) AS target
UNION ALL SELECT 'statuses', (SELECT count(*) FROM s_st), (SELECT count(*) FROM onboarding_status)
UNION ALL SELECT 'mime types', (SELECT count(*) FROM s_mime), (SELECT count(*) FROM mime_type)
UNION ALL SELECT 'templates', (SELECT count(*) FROM s_tpl), (SELECT count(*) FROM onboarding_template)
UNION ALL SELECT 'document templates', (SELECT count(*) FROM s_dt), (SELECT count(*) FROM document_template)
UNION ALL SELECT 'template identity attributes', (SELECT count(*) FROM s_tpl_ia), (SELECT count(*) FROM template_identity_attribute)
UNION ALL SELECT 'validation rules', (SELECT count(*) FROM s_rule), (SELECT count(*) FROM validation_rule)
UNION ALL SELECT 'requests', (SELECT count(*) FROM s_req), (SELECT count(*) FROM onboarding_request)
UNION ALL SELECT 'request identity attributes', (SELECT count(*) FROM s_req_ia), (SELECT count(*) FROM request_identity_attribute)
UNION ALL SELECT 'documents', (SELECT count(*) FROM s_doc), (SELECT count(*) FROM request_document)
UNION ALL SELECT 'documents with content', (SELECT count(*) FROM s_doc WHERE content IS NOT NULL), (SELECT count(*) FROM request_document WHERE content IS NOT NULL)
UNION ALL SELECT 'comments', (SELECT count(*) FROM s_comment), (SELECT count(*) FROM request_comment)
UNION ALL SELECT 'rule executions', (SELECT count(*) FROM s_exec), (SELECT count(*) FROM request_rule)
UNION ALL SELECT 'execution remarks', (SELECT count(*) FROM s_remark), (SELECT count(*) FROM request_rule WHERE remarks IS NOT NULL)
UNION ALL SELECT 'applicants (folded into requests)', (SELECT count(*) FROM s_app), (SELECT count(DISTINCT applicant_sub) FROM onboarding_request)
UNION ALL SELECT 'applicants without a Keycloak account (placeholder subject)', 0, (SELECT count(DISTINCT applicant_sub) FROM onboarding_request WHERE applicant_sub LIKE 'upstream-applicant:%');
