"""Adapter for running this suite against upstream onboarding-be 3.0.4 (experiments/upstream).

Only test SET-UP and CLEAN-UP go through here; no assertion is changed. Active when UPSTREAM_PSQL is set.
- Upstream answers 405 on DELETE /v1/onboardingRequests/{id} (declared in its own published contract), and
  409 on deleting a template that requests still reference. Clean-up therefore removes the scenario's
  requests straight in the test database. Scenarios that test DELETE itself still call the API and fail.
- Identity attribute codes come from the real Security Attributes Provider (SAP_IA_URL), not a stub.
"""
import os
import subprocess

import requests

PSQL = os.environ.get("UPSTREAM_PSQL")          # e.g. docker exec -i simpl-iaa-postgres-1 psql -U onboarding -d onboarding -At
SAP_IA_URL = os.environ.get("SAP_IA_URL")       # e.g. http://localhost:51103/tier1/v2/identityAttributes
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


def identity_attribute_codes():
    body = requests.get(SAP_IA_URL, timeout=10).json()
    items = body.get("items", body) if isinstance(body, dict) else body
    return [i["code"] for i in items if i.get("enabled", True)]


def delete_template(template_id):
    """Set-up only: removes a template the API refuses to delete (upstream answers 409 while requests or
    validation rules still reference it), with its requests, rules and links."""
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


# ---- through the Tier 1 gateway (UPSTREAM_GATEWAY set) --------------------------------------------------
# As deployed: management users (authority realm) on /onboardingManagementApi, applicants and throw-away
# users (onboarding realm) on /onboardingApplicantApi. A call without a token goes to the management prefix.
GATEWAY = os.environ.get("UPSTREAM_GATEWAY", "").rstrip("/")     # e.g. http://localhost:51100
MANAGEMENT_USERS = {"notary1", "manager1", "both1", "other1"}


def _management(user):
    return user in MANAGEMENT_USERS


def base_for(user, anonymous):
    prefix = "/onboardingManagementApi" if anonymous or _management(user) else "/onboardingApplicantApi"
    return GATEWAY + prefix


def token_url_for(user):
    realm = "authority" if _management(user) else "onboarding"
    return f"{GATEWAY}/auth/realms/{realm}/protocol/openid-connect/token"
