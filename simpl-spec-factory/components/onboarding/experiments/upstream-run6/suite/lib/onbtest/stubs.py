"""WireMock stubs of the services Onboarding calls (E6), at their real tier 1 v2 paths.

Every canned answer is validated against the neighbour's published contract (fixtures/contracts/)
before it is registered: a stub answer that breaks its contract would make the build look broken.
Paths are matched with a leading '.*' so the stubs work whatever base path the build configures in
front of /tier1/v2 (for example a /sapApi prefix). Suite-wide mappings have priority 3; scenario
mappings have priority 1 and are removed when the scenario ends."""
import copy
import json
import os
import time
import uuid

import jsonschema
import requests
import yaml

from . import config

ADMIN = config.STUBS_URL + "/__admin"
_CONTRACTS = {}
CONTRACT_FILES = {
    "idp": "identityprovider-tier1-v2.yaml",
    "sap": "securityattributesprovider-tier1-v2.yaml",
    "validator": "documentvalidator-v1.yaml",
}


def contract(name):
    if name not in _CONTRACTS:
        with open(os.path.join(config.FIXTURES, "contracts", CONTRACT_FILES[name])) as f:
            _CONTRACTS[name] = yaml.safe_load(f)
    return _CONTRACTS[name]


def _strict(schema):
    """OpenAPI 3.0 to JSON Schema: drop OpenAPI-only keys that jsonschema does not know."""
    if isinstance(schema, dict):
        out = {}
        for k, v in schema.items():
            if k in ("example", "examples", "x-microcks-refs", "deprecated", "readOnly", "writeOnly",
                     "discriminator", "xml", "externalDocs", "nullable"):
                continue
            out[k] = _strict(v)
        if schema.get("nullable") and "type" in out:
            out["type"] = [out["type"], "null"]
        return out
    if isinstance(schema, list):
        return [_strict(x) for x in schema]
    return schema


def validate(contract_name, schema_name, instance):
    """Validate a canned answer against a schema of the neighbour's contract (required fields, types,
    enums, additionalProperties). Raises AssertionError with the reason."""
    c = contract(contract_name)
    root = {"components": {"schemas": _strict(c["components"]["schemas"])},
            "$ref": f"#/components/schemas/{schema_name}"}
    try:
        jsonschema.validate(instance, root, cls=jsonschema.Draft7Validator)
    except jsonschema.ValidationError as e:
        raise AssertionError(f"stub answer breaks {contract_name}:{schema_name}: {e.message} at "
                             f"{list(e.absolute_path)}") from None


def _now_iso():
    return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())


# ---------------------------------------------------------------- canned answers, built from fixtures

def _fixture(name):
    with open(os.path.join(config.FIXTURES, "stubs", name)) as f:
        return json.load(f)


def participant_answer(participant_id, organization="Stub organisation", contact_email="contact@example.org"):
    body = _fixture("idp-participant-detail.json")
    body["id"] = participant_id
    body["organization"] = organization
    body["contactEmail"] = contact_email
    body["credential"]["participant"]["id"] = participant_id
    body["credential"]["participant"]["organization"] = organization
    validate("idp", "ParticipantDetailResponse", body)
    return body


def identity_attribute_catalogue():
    body = _fixture("sap-identity-attributes.json")
    validate("sap", "IdentityAttributePagedResponse", body)
    return body


def problem(status, title, kind):
    body = {"type": f"urn:problem-type:simpl:{kind}", "title": title, "status": status, "detail": title}
    validate("idp", "Problem", body)
    return body


def validator_rejection(document_name="document.pdf"):
    body = _fixture("validator-rejection.json")
    for err in body["errors"]:
        err["documentName"] = document_name
    validate("validator", "ValidationErrorResponse", body)
    return body


def validator_problem(status):
    body = {"type": "/error/internal-server-error" if status == 500 else "/error/gateway-timeout",
            "title": "Stubbed validator answer", "status": status, "detail": "stubbed"}
    validate("validator", "ProblemDetail", body)
    return body


# ---------------------------------------------------------------- WireMock admin

def admin_available():
    try:
        return requests.get(ADMIN + "/mappings", params={"limit": 1}, timeout=5).status_code == 200
    except requests.RequestException:
        return False


def add_mapping(mapping, scenario_ids=None):
    m = copy.deepcopy(mapping)
    m.setdefault("metadata", {})["suite"] = config.SUITE_TAG
    m.setdefault("priority", 1)
    r = requests.post(ADMIN + "/mappings", json=m, timeout=10)
    if r.status_code not in (200, 201):
        raise AssertionError(f"WireMock refused a mapping: {r.status_code} {r.text[:300]}")
    mid = r.json()["id"]
    if scenario_ids is not None:
        scenario_ids.append(mid)
    return mid


def remove_mapping(mid):
    try:
        requests.delete(f"{ADMIN}/mappings/{mid}", timeout=10)
    except requests.RequestException:
        pass


def remove_suite_mappings():
    try:
        requests.post(ADMIN + "/mappings/remove-by-metadata",
                      json={"matchesJsonPath": {"expression": "$.suite", "equalTo": config.SUITE_TAG}},
                      timeout=10)
    except requests.RequestException:
        pass


def json_response(status, body, content_type="application/json", delay_ms=None):
    resp = {"status": status, "headers": {"Content-Type": content_type}}
    if body is not None:
        resp["jsonBody"] = body
    if delay_ms:
        resp["fixedDelayMilliseconds"] = delay_ms
    return resp


def find_requests(method, url_path_pattern, body_contains=None):
    """Logged requests matching method and path; optionally only those whose body contains a text."""
    r = requests.post(ADMIN + "/requests/find", json={"method": method, "urlPathPattern": url_path_pattern},
                      timeout=10)
    r.raise_for_status()
    found = r.json().get("requests", [])
    if body_contains is not None:
        found = [x for x in found if body_contains in (x.get("body") or "")]
    return found


def wait_for_requests(method, url_path_pattern, minimum=1, body_contains=None, wait=config.JOURNAL_WAIT):
    deadline = time.time() + wait
    found = []
    while True:
        found = find_requests(method, url_path_pattern, body_contains)
        if len(found) >= minimum or time.time() > deadline:
            return found
        time.sleep(0.2)


# ---------------------------------------------------------------- suite-wide defaults

IDP_PARTICIPANTS = r".*/tier1/v2/participants"
IDP_PARTICIPANT = r".*/tier1/v2/participants/[0-9a-fA-F-]{36}"
SAP_ASSIGN = r".*/tier1/v2/participants/[^/]+/identityAttributes"
SAP_CATALOGUE = r".*/tier1/v2/identityAttributes"
DEFAULT_PARTICIPANT_ID = "6f1c2b9e-0d4a-4c51-9a83-5b7e2d9f4a10"


def install_defaults():
    """Suite-wide answers of the neighbours, as their contracts say. Scenario mappings win (priority 1)."""
    add_mapping({"priority": 3, "request": {"method": "POST", "urlPathPattern": IDP_PARTICIPANTS},
                 "response": json_response(201, participant_answer(DEFAULT_PARTICIPANT_ID))})
    add_mapping({"priority": 3, "request": {"method": "DELETE", "urlPathPattern": IDP_PARTICIPANT},
                 "response": {"status": 204}})
    add_mapping({"priority": 3, "request": {"method": "PUT", "urlPathPattern": SAP_ASSIGN},
                 "response": {"status": 204}})
    add_mapping({"priority": 3, "request": {"method": "GET", "urlPathPattern": SAP_CATALOGUE},
                 "response": json_response(200, identity_attribute_catalogue())})


def install_participant_for(organization, contact_email, scenario_ids):
    """Participant creation for one organisation answers a participant id of its own."""
    pid = str(uuid.uuid4())
    add_mapping({"priority": 1, "request": {
        "method": "POST", "urlPathPattern": IDP_PARTICIPANTS,
        "bodyPatterns": [{"matchesJsonPath": f"$[?(@.organization == '{organization}')]"}]},
        "response": json_response(201, participant_answer(pid, organization, contact_email))}, scenario_ids)
    return pid


def install_idp_failure(organization, kind, scenario_ids):
    """kind: 'fault' (connection reset: the dependency is unreachable) or an HTTP status."""
    req = {"method": "POST", "urlPathPattern": IDP_PARTICIPANTS,
           "bodyPatterns": [{"matchesJsonPath": f"$[?(@.organization == '{organization}')]"}]}
    if kind == "fault":
        resp = {"fault": "CONNECTION_RESET_BY_PEER"}
    else:
        status = int(kind)
        names = {400: ("Bad request", "badRequest"), 409: ("Conflict", "conflict"),
                 500: ("Internal Server Error", "internalServerError")}
        title, name = names.get(status, ("Error", "internalServerError"))
        resp = json_response(status, problem(status, title, name), "application/problem+json")
    return add_mapping({"priority": 1, "request": req, "response": resp}, scenario_ids)


def validator_path(rid, key):
    return f"/validator/{rid}-{key}"


def validator_uri(rid, key):
    return config.STUBS_INTERNAL_URL + validator_path(rid, key)


def install_validator(rid, key, outcome, scenario_ids, delay_ms=None, previous=None):
    """The Document Validation API v1 at {validationUri}/v1/validate (D22). It wants a bearer token
    (client credentials of onboarding-sa) and answers 401 without one. outcome: SUCCESS (204),
    REJECTED (400 with errors), or an HTTP status (400 without errors, 200 empty, 500, 502)."""
    for mid in previous or []:
        remove_mapping(mid)
    path = validator_path(rid, key) + "/v1/validate"
    if outcome == "SUCCESS":
        resp = {"status": 204}
    elif outcome == "REJECTED":
        resp = json_response(400, validator_rejection())
    else:
        status = int(outcome)
        if status == 200:
            resp = {"status": 200}
        elif status == 204:
            resp = {"status": 204}
        elif status == 400:
            body = {"type": "/error/bad-request", "title": "Bad request", "status": 400}
            validate("validator", "ProblemDetail", body)
            resp = json_response(400, body)
        else:
            resp = json_response(status, validator_problem(status))
    if delay_ms:
        resp["fixedDelayMilliseconds"] = delay_ms
    ids = [add_mapping({"priority": 1, "request": {
        "method": "POST", "urlPath": path,
        "headers": {"Authorization": {"matches": "(?i)bearer .+"}}}, "response": resp}, scenario_ids)]
    unauth = json_response(401, {"type": "/error/unauthorized", "title": "Unauthorized", "status": 401})
    ids.append(add_mapping({"priority": 2, "request": {"method": "POST", "urlPath": path},
                            "response": unauth}, scenario_ids))
    if os.environ.get("UPSTREAM_LENIENT_VALIDATOR") == "1":
        # experiments/upstream-run6, sensitivity run only: upstream 3.0.4 posts to {validationUri}/validate
        # without a token (D22 difference). Answer it the same way, to see the evaluation logic behind it.
        ids.append(add_mapping({"priority": 1, "request": {
            "method": "POST", "urlPath": validator_path(rid, key) + "/validate"}, "response": resp}, scenario_ids))
    return ids


def install_sap_failure(participant_id, kind, scenario_ids):
    """Identity attribute assignment for one participant fails. kind: 'fault' (unreachable) or an HTTP
    status the contract lists for PUT (400, 404, 500), with a Problem body valid against the SAP contract."""
    req = {"method": "PUT", "urlPathPattern": f".*/tier1/v2/participants/{participant_id}/identityAttributes"}
    if kind == "fault":
        resp = {"fault": "CONNECTION_RESET_BY_PEER"}
    else:
        status = int(kind)
        names = {400: ("Bad request", "badRequest"), 404: ("Not found", "notFound"),
                 500: ("Internal Server Error", "internalServerError")}
        title, name = names.get(status, ("Error", "internalServerError"))
        body = {"type": f"urn:problem-type:simpl:{name}", "title": title, "status": status, "detail": title}
        validate("sap", "Problem", body)
        resp = json_response(status, body, "application/problem+json")
    return add_mapping({"priority": 1, "request": req, "response": resp}, scenario_ids)
