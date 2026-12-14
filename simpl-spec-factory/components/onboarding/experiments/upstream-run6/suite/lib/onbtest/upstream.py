"""Adapter for running the run 6 suite against upstream onboarding-be 3.0.4 (experiments/upstream-run6).

Only test SET-UP and CLEAN-UP go through here; no assertion is changed. Active when UPSTREAM_PSQL is set.
Same approach as the run 3 adapter (experiments/upstream/suite/obtest/upstream.py):
- Upstream 3.0.4 answers 405 on DELETE /v1/onboardingRequests/{id} (the operation came after 3.0.4), and
  409 on deleting a template that requests or rules still reference. Clean-up then removes the rows
  straight in the test database. Scenarios that test DELETE itself still call the API and fail.
- Identity attribute codes come from the real Security Attributes Provider (SAP_IA_URL), not the stub
  catalogue (ONB-ATTR-1..4), because upstream checks codes against the real SAP.
"""
import os
import subprocess

import requests

PSQL = os.environ.get("UPSTREAM_PSQL")          # docker exec -i simpl-iaa-postgres-1 psql -U onboarding -d onboarding -At
SAP_IA_URL = os.environ.get("SAP_IA_URL")       # http://localhost:51103/tier1/v2/identityAttributes
active = bool(PSQL)


def sql(statement):
    out = subprocess.run(PSQL, shell=True, input=statement, capture_output=True, text=True, timeout=60)
    if out.returncode != 0:
        raise AssertionError(f"upstream SQL failed: {out.stderr[:300]}")
    return out.stdout


def _delete_where(where):
    sql(f"""
BEGIN;
CREATE TEMP TABLE gone AS SELECT id FROM onboarding_request WHERE {where};
DELETE FROM validation_rule_execution_remark WHERE execution_id IN
  (SELECT id FROM validation_rule_execution WHERE onboarding_request_id IN (SELECT id FROM gone));
UPDATE validation_rule_execution SET parent_execution_id = NULL WHERE onboarding_request_id IN (SELECT id FROM gone);
DELETE FROM validation_rule_execution WHERE onboarding_request_id IN (SELECT id FROM gone);
DELETE FROM document WHERE onboarding_request_id IN (SELECT id FROM gone);
DELETE FROM comment WHERE onboarding_request_id IN (SELECT id FROM gone);
DELETE FROM onboarding_request_identity_attribute WHERE onboarding_request_id IN (SELECT id FROM gone);
DELETE FROM onboarding_request WHERE id IN (SELECT id FROM gone);
COMMIT;
""")


def delete_request(req_id):
    _delete_where(f"id = '{req_id}'")


def delete_requests_of_template(template_id):
    _delete_where(f"onboarding_procedure_template_id = '{template_id}'")


def delete_template(template_id):
    """Removes a template the API refuses to delete, with its requests, rules and links."""
    delete_requests_of_template(template_id)
    t = f"'{template_id}'"
    sql(f"""
BEGIN;
UPDATE validation_rule SET parent_id = NULL WHERE onboarding_procedure_template_id = {t};
DELETE FROM validation_rule WHERE onboarding_procedure_template_id = {t};
DELETE FROM onboarding_procedure_template_identity_attribute WHERE onboarding_procedure_template_id = {t};
CREATE TEMP TABLE dts AS SELECT document_template_id AS id FROM onboarding_procedure_template_document_template
  WHERE onboarding_procedure_template_id = {t};
DELETE FROM onboarding_procedure_template_document_template WHERE onboarding_procedure_template_id = {t};
DELETE FROM validation_rule WHERE document_template_id IN (SELECT id FROM dts);
DELETE FROM document_template WHERE id IN (SELECT id FROM dts)
  AND id NOT IN (SELECT document_template_id FROM document)
  AND id NOT IN (SELECT document_template_id FROM onboarding_procedure_template_document_template);
DELETE FROM onboarding_procedure_template WHERE id = {t};
COMMIT;
""")


def identity_attribute_codes():
    body = requests.get(SAP_IA_URL, timeout=10).json()
    items = body.get("items", body) if isinstance(body, dict) else body
    return [i["code"] for i in items if i.get("enabled", True)]
